package net.xdclass.service;

import net.xdclass.controller.req.*;
import net.xdclass.dto.AccountFileDTO;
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
}
