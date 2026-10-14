package net.xdclass.service;

import net.xdclass.dto.AccountFileDTO;

import java.util.List;

public interface RecycleService {
    /**
     * 获取回收站列表
     * @param accountId
     * @return
     */
    List<AccountFileDTO> list(Long accountId);
}
