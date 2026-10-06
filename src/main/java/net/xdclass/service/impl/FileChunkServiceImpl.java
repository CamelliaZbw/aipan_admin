package net.xdclass.service.impl;

import com.amazonaws.services.s3.model.InitiateMultipartUploadResult;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import net.xdclass.component.StoreEngine;
import net.xdclass.config.MinioConfig;
import net.xdclass.controller.req.FileChunkInitTaskReq;
import net.xdclass.dto.FileChunkDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.FileChunkMapper;
import net.xdclass.mapper.StorageMapper;
import net.xdclass.model.FileChunkDO;
import net.xdclass.model.StorageDO;
import net.xdclass.service.FileChunkService;
import net.xdclass.util.CommonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;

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

    /**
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
        StorageDO storageDO = storageMapper.selectOne(new QueryWrapper<StorageDO>().eq("account_id", req.getAccountId()));
        if(storageDO.getUsedSize()+req.getTotalSize() > storageDO.getTotalSize()){
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }

        String objectKey = CommonUtil.getFilePath(req.getFilename());

        // 根据文件名推断内容类型
        String contentType = MediaTypeFactory.getMediaType(objectKey).orElse(MediaType.APPLICATION_OCTET_STREAM).toString();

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
}
