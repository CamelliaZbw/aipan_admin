package net.xdclass.service;

import net.xdclass.controller.req.FileBatchReq;
import net.xdclass.controller.req.FileUpdateReq;
import net.xdclass.controller.req.FileUploadReq;
import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.FolderTreeNodeDTO;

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
    int moveBatch(FileBatchReq req);
}
