package net.xdclass.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.component.StoreEngine;
import net.xdclass.config.MinioConfig;
import net.xdclass.controller.req.FileUpdateReq;
import net.xdclass.controller.req.FileUploadReq;
import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.FolderTreeNodeDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.enums.FileTypeEnum;
import net.xdclass.enums.FolderFlagEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.mapper.FileMapper;
import net.xdclass.model.AccountFileDO;
import net.xdclass.model.FileDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.util.CommonUtil;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AccountFileServiceImpl implements AccountFileService {
    @Resource
    private AccountFileMapper accountFileMapper;

    @Resource
    private StoreEngine fileStoreEngine;

    @Resource
    private MinioConfig minioConfig;

    @Resource
    private FileMapper fileMapper;
    /**
     * 通过父文件id和用户id查询子文件列表
     * @param parentId
     * @param acccountId
     * @return
     */
    @Override
    public List<AccountFileDTO> listFile(Long parentId, Long acccountId) {
        QueryWrapper<AccountFileDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("parent_id", parentId);
        queryWrapper.eq("account_id", acccountId);
        queryWrapper.orderByDesc("is_dir").orderByDesc("gmt_create");

        List<AccountFileDO> accountFileDOList = accountFileMapper.selectList(queryWrapper);
        List<AccountFileDTO> accountFileDTOList = SpringBeanUtil.copyProperties(accountFileDOList, AccountFileDTO.class);
        return accountFileDTOList;
    }

    /**
     * 创建文件夹
     * @param req
     * @return
     */
    @Override
    public Long createFolder(FolderCreateReq req) {
        AccountFileDTO accountFileDTO = AccountFileDTO.builder()
                .accountId(req.getAccountId())
                .fileName(req.getFolderName())
                .parentId(req.getParentId())
                .isDir(FolderFlagEnum.YES.getCode())
                .build();

        return saveAccountFile(accountFileDTO);
    }

    /**
     * 文件重命名
     * 1.检查对应的原文件是否存在
     * 2.新旧文件名称不能相同
     * 3.检查重命名后的文件名是否重复
     * @param req
     */
    @Override
    public void rename(FileUpdateReq req) {
        //1.检查对应的原文件是否存在
        AccountFileDO accountFileDO = accountFileMapper.selectOne(
                new QueryWrapper<AccountFileDO>()
                        .eq("id", req.getFileId())
                        .eq("account_id", req.getAccountId())
        );
        if(accountFileDO!=null){
            //2.新旧文件名称不能相同
            if(Objects.equals(accountFileDO.getFileName(), req.getNewFilename())){
                log.error("新旧文件名相同");
                throw new BizException(BizCodeEnum.FILE_RENAME_REPEAT);
            }else{
                //3.检查重命名后的文件名是否重复
                Long count = accountFileMapper.selectCount(
                        new QueryWrapper<AccountFileDO>()
                                .eq("file_name", req.getNewFilename())
                                .eq("parent_id", accountFileDO.getParentId())
                                .eq("account_id", req.getAccountId())
                );
                if(count>0){
                    log.error("文件名已经存在");
                    throw new BizException(BizCodeEnum.FILE_RENAME_REPEAT);
                }else{
                    accountFileDO.setFileName(req.getNewFilename());
                    accountFileMapper.updateById(accountFileDO);
                }
            }
        }else {
            log.error("文件不存在");
            throw new BizException(BizCodeEnum.FILE_NOT_EXISTS);
        }
    }

    /**
     * 获取文件树(非递归)
     * 1.获取所有文件夹
     * 2.创建文件树
     * @param accountId
     * @return
     */
    @Override
    public List<FolderTreeNodeDTO> folderTree(Long accountId) {
        //获取所有文件夹
        List<AccountFileDO> folderList = accountFileMapper.selectList(
                new QueryWrapper<AccountFileDO>()
                        .eq("account_id", accountId)
                        .eq("is_dir", FolderFlagEnum.YES.getCode())
        );
        if(CollectionUtils.isEmpty(folderList)){
            return List.of();
        }

        //构建Map key为文件夹id value为文件夹对象
        Map<Long, FolderTreeNodeDTO> folderMap = folderList.stream().collect(
                Collectors.toMap(
                        AccountFileDO::getId, accountFileDO ->
                                FolderTreeNodeDTO.builder()
                                        .id(accountFileDO.getId())
                                        .parentId(accountFileDO.getParentId())
                                        .label(accountFileDO.getFileName())
                                        .children(new ArrayList<>())
                                        .build()
                )
        );
        //构建文件树 遍历Map
        for(FolderTreeNodeDTO node : folderMap.values()){
            Long parentId = node.getParentId();
            if(parentId!=null && folderMap.containsKey(parentId)){
                //获取父节点
                FolderTreeNodeDTO parentNode = folderMap.get(parentId);
                //将node插入到父节点的children中
                parentNode.getChildren().add(node);
            }
        }
        List<FolderTreeNodeDTO> folderTreeNodeDTOS = folderMap.values()
                .stream().filter(node -> Objects.equals(node.getParentId(), 0L))
                .collect(Collectors.toList());
        return folderTreeNodeDTOS;
    }

    /**
     * 小文件上传
     * 1.上传文件到存储引擎
     * 2.保存文件的key和用户关系到数据库
     * @param req
     */
    @Override
    public void upload(FileUploadReq req) {
        //1.上传文件到存储引擎
        String storeFileObjectKey = storeFile(req);

        //2.保存文件的key和用户关系到数据库
        saveFileAndAccountFile(req,storeFileObjectKey);
    }

    /**
     * 保存文件和账号文件的关系到数据库
     * @param req
     * @param storeFileObjectKey
     */
    public void saveFileAndAccountFile(FileUploadReq req, String storeFileObjectKey) {
        //保存文件
        FileDO fileDO = saveFile(req,storeFileObjectKey);

        AccountFileDTO accountFileDTO = AccountFileDTO.builder()
                .accountId(req.getAccountId())
                .fileName(req.getFilename())
                .parentId(req.getParentId())
                .isDir(FolderFlagEnum.NO.getCode())
                .fileId(fileDO.getId())
                .fileSuffix(fileDO.getFileSuffix())
                .fileType(FileTypeEnum.fromExtension(fileDO.getFileSuffix()).name())
                .build();
        saveAccountFile(accountFileDTO);
    }

    private FileDO saveFile(FileUploadReq req, String storeFileObjectKey) {
        FileDO fileDO = FileDO.builder()
                .accountId(req.getAccountId())
                .fileName(req.getFilename())
                .fileSuffix(CommonUtil.getFileSuffix(req.getFilename()))
                .objectKey(storeFileObjectKey)
                .fileSize(req.getFile() != null ? req.getFile().getSize() : req.getFileSize())
                .identifier(req.getIdentifier()).build();
        fileMapper.insert(fileDO);
        return fileDO;
    }

    /**
     * 上传文件到存储引擎 返回文件的存储路径
     * @param req
     * @return
     */
    private String storeFile(FileUploadReq req) {
        String filePath = CommonUtil.getFilePath(req.getFilename());
        fileStoreEngine.upload(minioConfig.getBucketName(),filePath,req.getFile());
        return filePath;
    }

    /**
     * 处理用户和文件的管理关系 存储文件文件夹
     * 1.检查父文件是否存在
     * 2.检查是否重名
     * 3.保存相关关系
     * @param accountFileDTO
     * @return
     */
    private Long saveAccountFile(AccountFileDTO accountFileDTO){
        checkParentFileId(accountFileDTO);

        AccountFileDO accountFileDO = SpringBeanUtil.copyProperties(accountFileDTO, AccountFileDO.class);

        //检查文件是否重复 aa  aa(1) aa(2)
        processFileNameDuplicate(accountFileDO);

        //保存相关文件关系
        accountFileMapper.insert(accountFileDO);

        return accountFileDO.getId();
    }

    private void checkParentFileId(AccountFileDTO accountFileDTO){
        if(accountFileDTO.getParentId()!=0){
            AccountFileDO accountFileDO = accountFileMapper.selectOne(
                    new QueryWrapper<AccountFileDO>()
                            .eq("id", accountFileDTO.getParentId())
                            .eq("account_id", accountFileDTO.getAccountId())
            );
            if(accountFileDO==null){
                throw new BizException(BizCodeEnum.FILE_NOT_EXISTS);
            }
        }
    }

    private void processFileNameDuplicate(AccountFileDO accountFileDO){
        Long count = accountFileMapper.selectCount(
                new QueryWrapper<AccountFileDO>()
                        .eq("account_id", accountFileDO.getAccountId())
                        .eq("parent_id", accountFileDO.getParentId())
                        .eq("is_dir", accountFileDO.getIsDir())
                        .eq("file_name", accountFileDO.getFileName())
        );
        //有重复文件
        if(count>0){
            if(Objects.equals(accountFileDO.getIsDir(),FolderFlagEnum.YES.getCode())){
                accountFileDO.setFileName(accountFileDO.getFileName()+"_"+System.currentTimeMillis());
            }else{
                String[] split = accountFileDO.getFileName().split("\\.");
                accountFileDO.setFileName(split[0]+"_"+System.currentTimeMillis()+"."+split[1]);
            }
        }

    }
}
