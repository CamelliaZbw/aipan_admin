package net.xdclass.service;

import net.xdclass.controller.req.FileDelReq;
import net.xdclass.controller.req.FileRecycleReq;
import net.xdclass.dto.AccountFileDTO;

import java.util.List;

public interface RecycleService {
    /**
     * 获取回收站列表
     * @param accountId
     * @return
     */
    List<AccountFileDTO> list(Long accountId);

    /**
     * 彻底删除回收站文件
     * @param req
     */
    void delete(FileDelReq req);

    /**
     * 恢复回收站文件
     * @param req
     */
    void restoreFile(FileRecycleReq req);
}
