package net.xdclass.service.impl;

import lombok.extern.slf4j.Slf4j;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.model.AccountFileDO;
import net.xdclass.service.RecycleService;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class RecycleServiceImpl implements RecycleService {
    @Autowired
    private AccountFileMapper accountFileMapper;

    /**
     * 获取回收站列表
     * @param accountId
     * @return
     */
    @Override
    public List<AccountFileDTO> list(Long accountId) {
        List<AccountFileDO> recycleList = accountFileMapper.selectRecycleFiles(accountId,null);

        List<Long> fileIds= recycleList.stream().map(AccountFileDO::getId).toList();

        //只显示最外层文件和文件夹
        recycleList= recycleList.stream()
                .filter(accountFileDO -> !fileIds.contains(accountFileDO.getParentId()))
                .collect(Collectors.toList());

        return SpringBeanUtil.copyProperties(recycleList, AccountFileDTO.class);
    }
}
