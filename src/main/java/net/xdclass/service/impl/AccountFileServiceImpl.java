package net.xdclass.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.controller.req.FileUpdateReq;
import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.enums.FolderFlagEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.model.AccountFileDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class AccountFileServiceImpl implements AccountFileService {
    @Resource
    private AccountFileMapper accountFileMapper;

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
