package net.xdclass.service;

import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountFileDTO;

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
}
