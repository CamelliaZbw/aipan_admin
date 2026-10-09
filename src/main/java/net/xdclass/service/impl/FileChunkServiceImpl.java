package net.xdclass.service.impl;

import cn.hutool.core.date.DateTime;
import cn.hutool.core.date.DateUtil;
import com.amazonaws.HttpMethod;
import com.amazonaws.services.s3.model.*;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import net.xdclass.component.StoreEngine;
import net.xdclass.config.MinioConfig;
import net.xdclass.controller.req.FileChunkInitTaskReq;
import net.xdclass.controller.req.FileChunkMergeReq;
import net.xdclass.controller.req.FileUploadReq;
import net.xdclass.dto.FileChunkDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.FileChunkMapper;
import net.xdclass.mapper.StorageMapper;
import net.xdclass.model.FileChunkDO;
import net.xdclass.model.StorageDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.FileChunkService;
import net.xdclass.util.CommonUtil;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FileChunkServiceImpl implements FileChunkService {

    @Autowired
    private FileChunkMapper fileChunkMapper;

    @Autowired
    private StorageMapper storageMapper;

    @Autowired
    private StoreEngine storeEngine;

    @Autowired
    private MinioConfig minioConfig;
    @Autowired
    private AccountFileService accountFileService;

    /**
     * 初始化上传任务
     *
     * 检查存储空间是否够(合并文件的时候进行校验更新存储空间)
     * 根据文件名推断内容类型
     * 初始化分片上传,获取上传ID
     * 创建上传任务实体并设置相关属性
     * 将任务插入数据库，构建并返回任务信息DTO
     * @param req
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public FileChunkDTO initFileChunkTask(FileChunkInitTaskReq req) {
        //检查存储空间是否足够
        StorageDO storageDO = storageMapper.selectOne(new QueryWrapper<StorageDO>().eq("account_id", req.getAccountId()));
        if(storageDO.getUsedSize()+req.getTotalSize() > storageDO.getTotalSize()){
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }

        String objectKey = CommonUtil.getFilePath(req.getFilename());

        // 根据文件名推断内容类型
        String contentType = MediaTypeFactory.getMediaType(objectKey).orElse(MediaType.APPLICATION_OCTET_STREAM).toString();

        //配置元数据
        ObjectMetadata objectMetadata = new ObjectMetadata();
        objectMetadata.setContentType(contentType);

        //初始化文件上传分片
        InitiateMultipartUploadResult result = storeEngine.initMultipartUploadTask(minioConfig.getBucketName(), objectKey, objectMetadata);
        String uploadId = result.getUploadId();

        int ChunkNum = (int)Math.ceil(req.getTotalSize()*1.0/req.getChunkSize());

        FileChunkDO task = new FileChunkDO();
        task.setChunkNum(ChunkNum)
            .setAccountId(req.getAccountId())
            .setFileName(req.getFilename())
            .setTotalSize(req.getTotalSize())
            .setChunkSize(req.getChunkSize())
            .setIdentifier(req.getIdentifier())
            .setUploadId(uploadId)
            .setBucketName(minioConfig.getBucketName())
            .setObjectKey(objectKey);

        fileChunkMapper.insert(task);

        FileChunkDTO fileChunkDTO = new FileChunkDTO(task)
                .setFinished(false)
                .setExistParts(new ArrayList<>());

        return fileChunkDTO;
    }

    /**
     * 生成预签名URL
     * @param accountId
     * @param identifier
     * @param partNumber
     * @return
     */
    @Override
    public String genPreSignUploadUrl(Long accountId, String identifier, int partNumber) {
        FileChunkDO task = fileChunkMapper.selectOne(new QueryWrapper<FileChunkDO>()
                .eq("account_id", accountId)
                .eq("identifier", identifier)
        );

        if(task == null){
            throw new BizException(BizCodeEnum.FILE_CHUNK_TASK_NOT_EXISTS);
        }

        //配置过期时间
        DateTime expireTime = DateUtil.offsetMillisecond(new Date(), minioConfig.getPreSignUrlExpireTime().intValue());

        //生成预签名URL
        Map<String, Object> params = new HashMap<>();
        params.put("partNumber", partNumber);
        params.put("uploadId", task.getUploadId());
        URL url = storeEngine.genePreSignedUrl(minioConfig.getBucketName(), task.getObjectKey(), HttpMethod.PUT, expireTime, params);

        return url.toString();
    }

    /**
     * 合并分片
     *
     * 获取任务和分片列表，检查是否足够合并
     * 检查存储空间和更新
     * 合并分片
     * 判断合并分片是否成功
     * 存储文件和关联信息到数据库
     * 根据唯一标识符删除相关分片信息
     * @param req
     */
    @Override
    public void mergeFileChunk(FileChunkMergeReq req) {
        //1.获取任务和分片列表，检查是否足够合并
        FileChunkDO task = fileChunkMapper.selectOne(new QueryWrapper<FileChunkDO>()
                .eq("account_id", req.getAccountId())
                .eq("identifier", req.getIdentifier())
        );
        if(task==null){
            throw new BizException(BizCodeEnum.FILE_CHUNK_TASK_NOT_EXISTS);
        }

        //minio中的分片数量不足
        PartListing partListing = storeEngine.listMultipart(task.getBucketName(), task.getObjectKey(), task.getUploadId());
        List<PartSummary> parts = partListing.getParts();
        if(parts.size() != task.getChunkNum()){
            throw new BizException(BizCodeEnum.FILE_CHUNK_NOT_ENOUGH);
        }


        //2.检查存储空间和更新
        StorageDO storageDO = storageMapper.selectOne(new QueryWrapper<StorageDO>().eq("account_id", req.getAccountId()));
        if(storageDO.getUsedSize()+task.getTotalSize() > storageDO.getTotalSize()){
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }

        long totalSize = parts.stream().map(PartSummary::getSize).mapToLong(Long::longValue).sum();
        storageDO.setUsedSize(storageDO.getUsedSize() + totalSize);
        storageMapper.updateById(storageDO);

        //3.合并分片
        CompleteMultipartUploadResult result = storeEngine.mergeChunks(task.getBucketName(),
                task.getObjectKey(),
                task.getUploadId(),
                parts.stream().map(
                        part -> new PartETag(part.getPartNumber(), part.getETag()))
                        .collect(Collectors.toList()));

        if(result.getETag() != null) {
            FileUploadReq fileUploadReq = new FileUploadReq();
            fileUploadReq.setAccountId(req.getAccountId())
                    .setParentId(req.getParentId())
                    .setFileSize(totalSize)
                    .setIdentifier(req.getIdentifier())
                    .setFilename(task.getFileName())
                    .setFile(null);
            accountFileService.saveFileAndAccountFile(fileUploadReq,task.getObjectKey());

            fileChunkMapper.deleteById(new QueryWrapper<FileChunkDO>()
                    .eq("account_id", req.getAccountId())
                    .eq("identifier", req.getIdentifier()));
        }
    }

    /**
     * 获取上传进度
     * @param accountId
     * @param identifier
     * @return
     */
    @Override
    public FileChunkDTO listFileChunk(Long accountId, String identifier) {
        //查看分片任务是否存在
        FileChunkDO task = fileChunkMapper.selectOne(new QueryWrapper<FileChunkDO>()
                .eq("account_id", accountId)
                .eq("identifier", identifier));
        if(task == null){
            throw new BizException(BizCodeEnum.FILE_CHUNK_TASK_NOT_EXISTS);
        }

        FileChunkDTO result = SpringBeanUtil.copyProperties(task, FileChunkDTO.class);

        boolean exist = storeEngine.doesObjectExist(task.getBucketName(), task.getObjectKey());
        if(!exist){
            //未上传大文件
            PartListing partListing = storeEngine.listMultipart(task.getBucketName(), task.getObjectKey(), task.getUploadId());
            List<PartSummary> parts = partListing.getParts();

            if(parts.size() != task.getChunkNum()){
                //未上传完毕
                result.setFinished(false);
                result.setExistParts(parts);
            }else{
                //所有分片上传完毕 可合并
                result.setFinished(true);
                result.setExistParts(parts);
            }
        }

        return result;
    }
}
