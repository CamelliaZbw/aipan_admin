package net.xdclass.service;

import net.xdclass.controller.req.*;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.FileDownlowdDTO;
import net.xdclass.dto.FolderTreeNodeDTO;
import net.xdclass.model.AccountFileDO;

import java.util.List;

public interface AccountFileService {
    /**
     * 获取文件列表
     * @param parentId
     * @param acccountId
     * @return
     */
    List<AccountFileDTO> listFile(Long parentId, Long acccountId);

    /**
     * 创建文件夹
     * @param folderCreateReq
     * @return
     */
    Long createFolder(FolderCreateReq folderCreateReq);

    /**
     * 重命名文件夹
     * @param req
     */
    void rename(FileUpdateReq req);

    /**
     * 获取文件树
     * @param accountId
     * @return
     */
    List<FolderTreeNodeDTO> folderTree(Long accountId);

    /**
     * 上传小文件
     * @param req
     */
    void upload(FileUploadReq req);

    /**
     * 批量移动文件
     * @param req
     */
    void moveBatch(FileBatchReq req);

    /**
     * 批量文件删除
     * @param req
     */
    void delBatch(FileDelReq req);

    /**
     * 批量文件复制
     * @param req
     * @return
     */
    void copyBatch(FileBatchReq req);

    /**
     * 文件秒传
     * @param req
     */
    Boolean secondUpload(FileSecondUploadReq req);

    /**
     * 保存文件和用户的关系
     * @param req
     * @param storeFileObjectKey
     */
    void saveFileAndAccountFile(FileUploadReq req, String storeFileObjectKey);

    /**
     * 批量检查文件是否合法
     * @param fileIds
     * @param accountId
     * @return
     */
    List<AccountFileDO> checkFileIdLegal(List<Long> fileIds, Long accountId);

    /**
     * 递归处理将子文件夹放入list中
     * @param accountFileDOList 子文件夹存放
     * @param prepareAccountFileDOS 要移动的文件
     * @param onlyDir 是否只存文件夹
     */
    void findAllAccountFileDOWithRecur(List<AccountFileDO> accountFileDOList, List<AccountFileDO> prepareAccountFileDOS, boolean onlyDir);

    /**
     * 递归处理将(子文件)文件夹放入list中
     * @param accountFileDOList
     * @param targetParentId
     */
    List<AccountFileDO> findBatchCopyFileDOWithRecur(List<AccountFileDO> accountFileDOList,Long targetParentId);

    /**
     * 判断剩余空间是否能够存放文件
     * @param accountId
     * @param fileSize
     * @return
     */
    boolean checkAndUpdateCapacity(Long accountId, Long fileSize);

    /**
     * 处理文件重命名
     * @param accountFileDO
     */
    Long processFileNameDuplicate(AccountFileDO accountFileDO);

    /**
     * 文件搜索
     * @param accountId
     * @param search
     * @return
     */
    List<AccountFileDTO> search(Long accountId, String search);

    /**
     * 批量文件下载
     * @param req
     * @return
     */
    List<FileDownlowdDTO> batchDownloadUrl(FileDownloadReq req);
}
