package net.xdclass.service.impl;

import lombok.extern.slf4j.Slf4j;
import net.xdclass.controller.req.FileDelReq;
import net.xdclass.controller.req.FileRecycleReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.enums.FolderFlagEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.model.AccountFileDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.RecycleService;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
@Slf4j
public class RecycleServiceImpl implements RecycleService {
    @Autowired
    private AccountFileMapper accountFileMapper;
    @Autowired
    private AccountFileService accountFileService;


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

    /**
     * 彻底删除回收站文件
     *
     * 文件ID数量是否合法
     * 判断文件是否是文件夹，文件夹的话需要递归获取里面子文件ID，然后进行批量删除
     * 批量删除回收站文件
     * @param req
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(FileDelReq req) {
        List<AccountFileDO> prepareAccountFileDOS = accountFileMapper.selectRecycleFiles(req.getAccountId(), req.getFileIds());

        if(prepareAccountFileDOS.size() != req.getFileIds().size()){
            log.error("彻底删除错误");
            throw new BizException(BizCodeEnum.FILE_RECYCLE_ILLEGAL);
        }

        List<AccountFileDO> allRecords= new ArrayList<>();

        //递归获取所有删除子文件
        findAllAccountFileDoWithRecur(allRecords,prepareAccountFileDOS,false);

        List<Long> recycleFileIds = allRecords.stream().map(AccountFileDO::getId).toList();

        accountFileMapper.deleteRecycle(recycleFileIds);
    }

    /**
     * 递归获取所有删除子文件
     * @param accountFileDOList
     * @param prepareAccountFileDOS
     * @param onlyFolder
     */
    private void findAllAccountFileDoWithRecur (List<AccountFileDO> accountFileDOList, List<AccountFileDO> prepareAccountFileDOS , boolean onlyFolder ) {
        for(AccountFileDO accountFileDO : prepareAccountFileDOS){
            if(Objects.equals(accountFileDO.getIsDir(), FolderFlagEnum.YES.getCode())){
                List<AccountFileDO> children = accountFileMapper.selectRecycleChildFiles(accountFileDO.getId(),accountFileDO.getAccountId());

                findAllAccountFileDoWithRecur(accountFileDOList,children,onlyFolder);
            }
            if(!onlyFolder || Objects.equals(accountFileDO.getIsDir(), FolderFlagEnum.YES.getCode())){
                accountFileDOList.add(accountFileDO);
            }
        }
    }

    /**
     * 恢复回收站的文件
     *
     * 检查是否满足：文件ID数量是否合法
     * 还原前的父文件和当前文件夹是否有重复名称的文件和文件夹
     * 判断文件是否是文件夹，文件夹的话需要递归获取里面子文件ID，才可以进行批量还原
     * 检查空间是否足够
     * 批量还原文件
     * @param req
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restoreFile(FileRecycleReq req) {
        List<AccountFileDO> accountFileDOS = accountFileMapper.selectRecycleFiles(req.getAccountId(), req.getFileIds());
        if(accountFileDOS.size() != req.getFileIds().size()){
            log.error("恢复失败");
            throw new BizException(BizCodeEnum.FILE_RECYCLE_ILLEGAL);
        }

        accountFileDOS.forEach(accountFileDO -> {
            Long selectCount = accountFileService.processFileNameDuplicate(accountFileDO);
            if(selectCount > 0){
                accountFileMapper.updateRecycleFile(accountFileDO.getId(),accountFileDO.getFileName());
            }
        });
        List<AccountFileDO> accountFileDOList = new ArrayList<>();
        findAllAccountFileDoWithRecur(accountFileDOList,accountFileDOS,false);

        long fileSize = accountFileDOList.stream().mapToLong(AccountFileDO::getFileSize).sum();

        accountFileService.checkAndUpdateCapacity(req.getAccountId(), fileSize);

         accountFileMapper.restoreRecycleFile(accountFileDOList);

    }
}
