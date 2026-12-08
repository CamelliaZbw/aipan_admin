package net.xdclass.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.component.StoreEngine;
import net.xdclass.config.AccountConfig;
import net.xdclass.config.MinioConfig;
import net.xdclass.controller.req.*;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.FileDownlowdDTO;
import net.xdclass.dto.FolderTreeNodeDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.enums.FileTypeEnum;
import net.xdclass.enums.FolderFlagEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.mapper.FileMapper;
import net.xdclass.mapper.StorageMapper;
import net.xdclass.model.AccountFileDO;
import net.xdclass.model.FileDO;
import net.xdclass.model.StorageDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.util.CommonUtil;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;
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

    @Resource
    private StorageMapper storageMapper;

    @Autowired
    private StoreEngine storeEngine;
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
        if(CollectionUtils.isEmpty(accountFileDOList)){
            throw new BizException(BizCodeEnum.FILE_TARGET_PARENT_ILLEGAL);
        }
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
                .fileSize(0L)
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
    @Transactional(rollbackFor = Exception.class)
    public void upload(FileUploadReq req) {
        //判断剩余空间是否能够存放文件
        boolean storageEnough = checkAndUpdateCapacity(req.getAccountId(), req.getFile().getSize());

        if (storageEnough){
            //1.上传文件到存储引擎
            String storeFileObjectKey = storeFile(req);

            //2.保存文件的key和用户关系到数据库
            saveFileAndAccountFile(req,storeFileObjectKey);
        }else{
            log.error("存储空间不足");
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }

    }

    /**
     * 判断剩余空间是否能够存放文件
     * @param accountId
     * @param fileSize
     * @return
     */
    @Override
    public boolean checkAndUpdateCapacity(Long accountId, Long fileSize) {
        //1.判断剩余空间是否能够存放文件
        StorageDO storageDO = storageMapper.selectOne(new QueryWrapper<StorageDO>().eq("account_id", accountId));
        if (storageDO.getUsedSize() + fileSize <= storageDO.getTotalSize()){
            //2.增加用户的存储空间使用
            storageDO.setUsedSize(storageDO.getUsedSize() + fileSize);
            storageMapper.updateById(storageDO);
            return true;
        }else{
            return false;
        }
    }

    /**
     * 保存文件和账号文件的关系到数据库
     * @param req
     * @param storeFileObjectKey
     */
    @Override
    public void saveFileAndAccountFile(FileUploadReq req, String storeFileObjectKey) {
        //保存文件
        FileDO fileDO = saveFile(req,storeFileObjectKey);

        AccountFileDTO accountFileDTO = AccountFileDTO.builder()
                .accountId(req.getAccountId())
                .fileName(req.getFilename())
                .parentId(req.getParentId())
                .isDir(FolderFlagEnum.NO.getCode())
                .fileId(fileDO.getId())
                .fileSize(req.getFile() != null ? req.getFile().getSize() : req.getFileSize())
                .fileSuffix(fileDO.getFileSuffix())
                .fileType(FileTypeEnum.fromExtension(fileDO.getFileSuffix()).name())
                .build();
        saveAccountFile(accountFileDTO);
    }

    /**
     * 将文件插入到数据库中的file表中
     * @param req
     * @param storeFileObjectKey
     * @return
     */
    private FileDO saveFile(FileUploadReq req, String storeFileObjectKey) {
        //将文件插入到数据库中的file表中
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

    /**
     * 查看父文件夹是否存在
     * @param accountFileDTO
     */
    private void checkParentFileId(AccountFileDTO accountFileDTO){
        if(accountFileDTO.getParentId()!=0){
            AccountFileDO accountFileDO = accountFileMapper.selectOne(
                    new QueryWrapper<AccountFileDO>()
                            .eq("id", accountFileDTO.getParentId())
                            .eq("account_id", accountFileDTO.getAccountId())
            );
            if(accountFileDO==null){
                throw new BizException(BizCodeEnum.FILE_TARGET_PARENT_ILLEGAL);
            }
        }
    }

    /**
     * 处理文件名重复
     * @param accountFileDO
     */
    @Override
    public Long processFileNameDuplicate(AccountFileDO accountFileDO){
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

        return count;
    }

    /**
     * 批量移动文件
     * 1.查看被转移的文件id是否合法
     * 2.查看目标文件夹id是否合法（非文件和非子文件夹）
     * 3.处理重复名修改父id
     * @param req
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void moveBatch(FileBatchReq req) {
        //1.查看被转移的文件id是否合法
        List<AccountFileDO> accountFileDOList = checkFileIdLegal(req.getFileIds(), req.getAccountId());

        //2.查看目标文件夹id是否合法（非文件和非子文件夹）
        checkTargetPatentIdLegal(req);

        //3.处理重复名修改父id
        accountFileDOList.forEach(this::processFileNameDuplicate);

        //4.更新父文件夹id
        accountFileDOList.forEach(accountFileDO -> {
            accountFileDO.setParentId(req.getTargetParentId());
        });

        for (AccountFileDO accountFileDO : accountFileDOList) {
            if (accountFileMapper.updateById(accountFileDO) < 0) {
                log.error("文件移动失败");
                throw new BizException(BizCodeEnum.FILE_BATCH_UPDATE_ERROR);
            }
        }
    }

    /**
     * 检查父id是否合法（非文件和非子文件夹）
     * @param req
     */
    private void checkTargetPatentIdLegal(FileBatchReq req){
        //1、目标文件夹ID 必须是当前用户的文件夹，不能是文件
        AccountFileDO targetParentFolder  = accountFileMapper.selectOne(
                new QueryWrapper<AccountFileDO>()
                        .eq("id", req.getTargetParentId())
                        .eq("account_id", req.getAccountId())
                        .eq("is_dir", FolderFlagEnum.YES.getCode())
        );
        if(targetParentFolder==null){
            log.error("目标文件夹不存在");
            throw new BizException(BizCodeEnum.FILE_BATCH_UPDATE_ERROR);
        }

        /**
         * 2、要操作（移动、复制）的文件列表不能包含是目标文件夹的子文件夹
         * 思路：
         * 1、查询批量操作中的文件夹和子文件夹,递归处理
         * 2、判断是否在里面
         */

        //1、查询批量操作中的文件夹和子文件夹
        List<AccountFileDO> prepareAccountFileDOS = accountFileMapper.selectList(new QueryWrapper<AccountFileDO>()
                .in("id", req.getFileIds())
                .eq("account_id", req.getAccountId())
                .eq("is_dir", FolderFlagEnum.YES.getCode())
        );
        List<AccountFileDO> accountFileDOList = new ArrayList<>();

        //递归处理
        findAllAccountFileDOWithRecur(accountFileDOList,prepareAccountFileDOS,false);

        /**
         * 2、判断是否在里面
         */
        if(accountFileDOList.stream().anyMatch(
                accountFileDO -> accountFileDO.getId().equals(req.getTargetParentId()))
        ){
            log.error("目标文件夹不能是被操作文件夹的子文件夹");
            throw new BizException(BizCodeEnum.FILE_BATCH_UPDATE_ERROR);
        }
    }

    /**
     * 递归处理将子文件夹放入list中
     * @param accountFileDOList 子文件夹存放
     * @param prepareAccountFileDOS 要移动的文件
     * @param onlyDir 是否只存文件夹
     */
    @Override
    public void findAllAccountFileDOWithRecur(List<AccountFileDO> accountFileDOList, List<AccountFileDO> prepareAccountFileDOS, boolean onlyDir){
        //遍历
        for(AccountFileDO accountFileDO : prepareAccountFileDOS){
            //判断元素是否是文件夹
            if(Objects.equals(accountFileDO.getIsDir(), FolderFlagEnum.YES.getCode())){
                //获取对应的子文件
                QueryWrapper queryWrapper = new QueryWrapper();
                queryWrapper.eq("parent_id", accountFileDO.getId());
                queryWrapper.eq("account_id", accountFileDO.getAccountId());
                List<AccountFileDO> children = accountFileMapper.selectList(queryWrapper);

                findAllAccountFileDOWithRecur(accountFileDOList,children,onlyDir);
            }
            if(!onlyDir || Objects.equals(accountFileDO.getIsDir(), FolderFlagEnum.YES.getCode())){
                accountFileDOList.add(accountFileDO);
            }
        }
    }

    /**
     * 判断文件id是否合法
     * @param fileIds
     * @param accountId
     * @return
     */
    public List<AccountFileDO> checkFileIdLegal(List<Long> fileIds, Long accountId){
        List<AccountFileDO> accountFileDOList = accountFileMapper.selectList(
                new QueryWrapper<AccountFileDO>()
                        .in("id", fileIds)
                        .eq("account_id", accountId)
        );

        if(accountFileDOList.size() != fileIds.size()){
            log.error("文件id数量不合法，id={}", fileIds);
            throw new BizException(BizCodeEnum.FILE_BATCH_UPDATE_ERROR);
        }

        return accountFileDOList;
    }

    /**
     * 批量删除文件
     * 1 检查是否满足：1、文件ID数量是否合法，2、文件是否属于当前用户
     * 2 判断文件是否是文件夹，文件夹的话需要递归获取里面子文件ID，然后进行批量删除
     * 3 需要更新账号存储空间使用情况
     * 4 批量删除账号映射文件，考虑回收站如何设计
     */
    @Override
    public void delBatch(FileDelReq req) {
        //1 检查是否满足：1、文件ID数量是否合法，2、文件是否属于当前用户
        List<AccountFileDO> accountFileDOList = checkFileIdLegal(req.getFileIds(), req.getAccountId());

        List<AccountFileDO> storeAccountFileDOList = new ArrayList<>();

        //2 判断文件是否是文件夹，文件夹的话需要递归获取里面子文件ID，然后进行批量删除
        findAllAccountFileDOWithRecur(storeAccountFileDOList, accountFileDOList, false);

        //3 需要更新账号存储空间使用情况
        long allFileSize = storeAccountFileDOList
                .stream()
                .filter(file -> file.getIsDir().equals(FolderFlagEnum.NO.getCode()))
                .mapToLong(AccountFileDO::getFileSize)
                .sum();
        StorageDO storageDO = storageMapper.selectOne(new QueryWrapper<StorageDO>().eq("account_id", req.getAccountId()));
        storageDO.setUsedSize(storageDO.getUsedSize() - allFileSize);
        storageMapper.updateById(storageDO);

        // 4 批量删除账号映射文件，考虑回收站如何设计
        List<Long> allFolderId = storeAccountFileDOList.stream().map(AccountFileDO::getId).collect(Collectors.toList());
        accountFileMapper.deleteBatchIds(allFolderId);
    }

    /**
     * 批量复制文件
     * 1.复制的id是否合法
     * 2.目标文件夹是否合法
     * 3.进行拷贝 递归
     * 4.计算存储空间 更新账号存储空间使用情况
     * 5.存储文件
     * @param req
     * @return
     */
    @Override
    public void copyBatch(FileBatchReq req) {
        //1.复制的id是否合法
        List<AccountFileDO> prepareAccountFileDOS = checkFileIdLegal(req.getFileIds(), req.getAccountId());

        //2.目标文件夹是否合法
        checkTargetPatentIdLegal(req);

        //3.进行拷贝 递归
        List<AccountFileDO> accountFileDOS = findBatchCopyFileDOWithRecur(prepareAccountFileDOS,req.getTargetParentId());

        //4 计算存储空间 更新账号存储空间使用情况
        long sum = accountFileDOS.stream()
                .filter(file -> Objects.equals(file.getIsDir(), FolderFlagEnum.NO.getCode()))
                .mapToLong(AccountFileDO::getFileSize).sum();

        boolean isCapacityEnough = checkAndUpdateCapacity(req.getAccountId(), sum);

        if(isCapacityEnough){
            log.info("存储空间充足，进行文件复制");
            accountFileMapper.insertFileBatch(accountFileDOS);
        }else{
            log.error("存储空间不足");
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }
    }

    /**
     * 递归处理将(子文件)文件夹放入list中
     * @param accountFileDOList
     * @param targetParentId
     */
    @Override
    public List<AccountFileDO> findBatchCopyFileDOWithRecur(
            List<AccountFileDO> accountFileDOList,Long targetParentId
    ){
        List<AccountFileDO> accountFileDOS = new ArrayList<>();
        accountFileDOList.forEach(accountFileDO -> {doCopyChildRecord(accountFileDOS, accountFileDO, targetParentId);});
        return accountFileDOS;
    }

    /**
     * 递归处理 包括子文件夹和子文件
     * @param accountFileDOS
     * @param accountFileDO
     * @param targetParentId
     */
    private void doCopyChildRecord(List<AccountFileDO> accountFileDOS, AccountFileDO accountFileDO, Long targetParentId){
        Long oldId = accountFileDO.getId();

        accountFileDO.setParentId(targetParentId);
        accountFileDO.setId(IdUtil.getSnowflakeNextId());
        accountFileDO.setGmtCreate(null);
        accountFileDO.setGmtModified(null);

        processFileNameDuplicate(accountFileDO);

        accountFileDOS.add(accountFileDO);

        if (Objects.equals(accountFileDO.getIsDir(), FolderFlagEnum.YES.getCode())){
            List<AccountFileDO> childFileList =  findChildAccountFile(oldId, accountFileDO.getAccountId());
            if (CollectionUtils.isEmpty(childFileList)){
                return;
            }else{
                childFileList.forEach(childFile -> doCopyChildRecord(accountFileDOS, childFile, accountFileDO.getId()));
            }
        }

    }

    /**
     * 通过父Id查询子文件
     * @param oldId
     * @param accountId
     * @return
     */
    private List<AccountFileDO> findChildAccountFile(Long oldId, Long accountId) {
        return accountFileMapper.selectList(new QueryWrapper<AccountFileDO>()
                .eq("parent_id", oldId)
                .eq("account_id", accountId));
    }

    /**
     * 文件秒传
     * 1.文件是否已经存在
     * 2.检查空间是否充足
     * 3.重新绑定关系
     * @param req
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean secondUpload(FileSecondUploadReq req) {
        //1.文件是否已经存在
        FileDO fileDO = fileMapper.selectOne(new QueryWrapper<FileDO>()
                .eq("identifier", req.getIdentifier()));
        //2.检查空间是否充足
        if(fileDO!=null && checkAndUpdateCapacity(req.getAccountId(), fileDO.getFileSize())){
            AccountFileDTO accountFileDTO = AccountFileDTO.builder()
                    .id(IdUtil.getSnowflakeNextId())
                    .accountId(req.getAccountId())
                    .isDir(FolderFlagEnum.NO.getCode())
                    .parentId(req.getParentId())
                    .fileId(fileDO.getId())
                    .fileSize(fileDO.getFileSize())
                    .fileSuffix(fileDO.getFileSuffix())
                    .fileName(req.getFilename())
                    .fileType(FileTypeEnum.fromExtension(fileDO.getFileSuffix()).name())
                    .del(false)
                    .gmtCreate(new Date())
                    .gmtModified(new Date())
                    .build();
            saveAccountFile(accountFileDTO);
            return true;
        }else{
            log.error("文件不存在，或者空间不足");
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }
    }

    /**
     * 文件搜索
     * @param accountId
     * @param search
     * @return
     */
    @Override
    public List<AccountFileDTO> search(Long accountId, String search) {
        List<AccountFileDO> accountFileDOS = accountFileMapper.selectList(new QueryWrapper<AccountFileDO>()
                .eq("account_id", accountId)
                .like("file_name", search)
                .orderByDesc("gmt_create")
                .last("limit 10")
        );
        return SpringBeanUtil.copyProperties(accountFileDOS, AccountFileDTO.class);
    }

    @Override
    public List<FileDownlowdDTO> batchDownloadUrl(FileDownloadReq req) {
        List<AccountFileDO> prepareAccountFileDOS = checkFileIdLegal(req.getFileIds(),req.getAccountId());

        //获取要下载的文件对象 包括文件夹里的子文件
        List<AccountFileDO> accountFileDOS = new ArrayList<>();

        findAllAccountFileDOWithRecur(accountFileDOS,prepareAccountFileDOS,false);

        List<Long> fileIds = accountFileDOS.stream()
                .filter(file->file.getIsDir().equals(FolderFlagEnum.NO.getCode()))
                .map(AccountFileDO::getFileId)
                .toList();
        List<FileDO> fileDOS = fileMapper.selectBatchIds(fileIds);

        //获取对应的downloadUrl
        List<FileDownlowdDTO> fileDownloadDTOS = new ArrayList<>();

        fileDOS.forEach(fileDO -> {
            String downloadUrl = storeEngine.getDownloadUrl(minioConfig.getBucketName(), fileDO.getObjectKey(), minioConfig.getPreSignUrlExpireTime(), TimeUnit.MILLISECONDS);
            FileDownlowdDTO fileDownlowdDTO = new FileDownlowdDTO(fileDO.getFileName(), downloadUrl );
            fileDownloadDTOS.add(fileDownlowdDTO);
        });
        return fileDownloadDTOS ;
    }
}
