package net.xdclass.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.config.AccountConfig;
import net.xdclass.controller.req.*;
import net.xdclass.dto.*;
import net.xdclass.enums.*;
import net.xdclass.exception.BizException;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.mapper.*;
import net.xdclass.model.*;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.ShareService;
import net.xdclass.util.JwtUtil;
import net.xdclass.util.SpringBeanUtil;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@Slf4j
public class ShareServiceImpl implements ShareService {

    @Autowired
    private ShareMapper shareMapper;

    @Autowired
    private ShareFileMapper shareFileMapper;

    @Autowired
    private AccountFileService accountFileService;

    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private AccountFileMapper accountFileMapper;

    /**
     * 获取我的分享列表
     * @return
     */
    @Override
    public List<ShareDTO> listShare() {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        List<ShareDO> shareDOS = shareMapper.selectList(new QueryWrapper<ShareDO>()
                .eq("account_id", accountId)
                .orderByDesc("gmt_create")
        );
        List<ShareDTO> shareDTOS = SpringBeanUtil.copyProperties(shareDOS, ShareDTO.class);
        return shareDTOS;
    }

    /**
     * 创建分享链接
     *
     * 检查分享文件的权限
     * 生成分享链接和持久化数据库
     * 生成分享详情和持久化数据库
     * @param req
     * @return
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public ShareDTO createShare(ShareCreateReq req) {
        //1.检查分享文件的权限
        List<Long> fileIds = req.getFileIds();
        List<AccountFileDO> accountFileDOS = accountFileService.checkFileIdLegal(fileIds, req.getAccountId());

        //2.生成分享链接和持久化数据库
        Integer shareDayType = req.getShareDayType();
        Integer shareDays = ShareDayTypeEnum.getDayByType(shareDayType);
        Long shareId = IdUtil.getSnowflakeNextId();

        String shareUrl = AccountConfig.PAN_FRONT_ADMIN_SHARE_API +shareId;
        log.info("shareUrl:{}",shareUrl);

        ShareDO shareDO = ShareDO.builder().id(shareId)
                        .shareName(req.getShareName())
                        .shareType(req.getShareType())
                        .shareDayType(req.getShareDayType())
                        .shareDay(shareDays)
                        .shareUrl(shareUrl)
                        .shareStatus(ShareStatusEnum.USED.name())
                        .accountId(req.getAccountId()).build();

        //设置过期时间
        if(ShareDayTypeEnum.PERMANENT.getDayType().equals(shareDayType)){
            shareDO.setShareEndTime(
                    Date.from(LocalDate.of(9999,12,31)
                            .atStartOfDay(ZoneId.systemDefault()).toInstant())
            );
        }else{
            shareDO.setShareEndTime(new Date(System.currentTimeMillis() + shareDays * 24L*60*60*1000));
        }
        //设置提取码
        if(shareDO.getShareType().equals(ShareTypeEnum.NEED_CODE.name())){
            //生成提取码 六位
            String code = RandomStringUtils.randomAlphabetic(6).toUpperCase();
            shareDO.setShareCode(code);

        }
        shareMapper.insert(shareDO);

        List<AccountFileDO> shareAccountFileDOS = new ArrayList<>();
        accountFileService.findAllAccountFileDOWithRecur(shareAccountFileDOS,accountFileDOS,false);
        List<Long> shareIds = shareAccountFileDOS.stream().map(AccountFileDO::getId).toList();
        //3.生成分享详情和持久化数据库
        List<ShareFileDO> shareFileDOS = new ArrayList<>();
        shareIds.forEach(fileId -> {
            AccountFileDO accountFileDO = accountFileMapper.selectById(fileId);
            ShareFileDO shareFileDO = ShareFileDO.builder()
                    .shareId(shareId)
                    .id(IdUtil.getSnowflakeNextId())
                    .accountId(req.getAccountId())
                    .parentAccountFileId(accountFileDO.getParentId())
                    .accountFileId(fileId)
                    .build();
            shareFileDOS.add(shareFileDO);
        });

        shareFileMapper.insertBatch(shareFileDOS);

        ShareDTO shareDTO = SpringBeanUtil.copyProperties(shareDO, ShareDTO.class);
        return shareDTO;
    }

    /**
     * 取消分享
     * @param req
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelShare(ShareCancelReq req) {
        List<ShareDO> shareDOS = shareMapper.selectList(new QueryWrapper<ShareDO>()
                .eq("account_id", req.getAccountId())
                .in("id", req.getShareIds())
        );

        if(shareDOS.size()!=req.getShareIds().size()){
            throw new BizException(BizCodeEnum.SHARE_CANCEL_ILLEGAL);
        }

       //删除分享链接
        shareMapper.deleteBatchIds(req.getShareIds());
        // 删除分享详情
        shareFileMapper.delete(new QueryWrapper<ShareFileDO>()
                .in( "share_id",req.getShareIds()));
    }

    /**
     * 分享访问
     *
     * 检查分享状态
     * 查询分享记录实体
     * 查询分享者信息
     * 判断是否需要生成校验码,不需要的话可以直接生成分享token
     * @param shareId
     * @return
     */
    @Override
    public ShareSimpleDTO simpleDetail(Long shareId) {
        //检查分享状态
        ShareDO shareDO = checkShareStatus(shareId);

        ShareSimpleDTO shareSimpleDTO = SpringBeanUtil.copyProperties(shareDO, ShareSimpleDTO.class);

        //获取分享人
        ShareAccountDTO shareAccountDTO = getShareAccount(shareDO.getAccountId());
        shareSimpleDTO.setShareAccountDTO(shareAccountDTO);

        if(shareSimpleDTO.getShareType().equals(ShareTypeEnum.NO_CODE.name())){
            //生成对应的分享token
            String shareToken = JwtUtil.geneShareJWT(shareId);
            shareSimpleDTO.setShareToken(shareToken);
        }

        return shareSimpleDTO;
    }

    /**
     * 获取分享人
     * @param accountId
     * @return
     */
    private ShareAccountDTO getShareAccount(Long accountId) {
        if(accountId!=null){
            AccountDO accountDO = accountMapper.selectById(accountId);
            if(accountDO!=null){
                ShareAccountDTO shareAccountDTO = SpringBeanUtil.copyProperties(accountDO, ShareAccountDTO.class);
                shareAccountDTO.setAccountId(accountId);
                return shareAccountDTO;
            }
        }
        return null;
    }

    /**
     * 检查分享状态
     * @param shareId
     * @return
     */
    private ShareDO checkShareStatus(Long shareId) {
        ShareDO shareDO = shareMapper.selectById(shareId);
        if(shareDO==null){
            log.error("分享不存在:{}",shareId);
            throw new BizException(BizCodeEnum.SHARE_NOT_EXIST);
        }
        if (shareDO.getShareStatus().equals(ShareStatusEnum.EXPIRED.name())) {
            log.info("分享已过期:{}",shareId);
            throw new BizException(BizCodeEnum.SHARE_EXPIRED);
        }

        if(shareDO.getShareEndTime().getTime()<System.currentTimeMillis()){
            log.info("分享已过期:{}",shareId);
            shareDO.setShareStatus(ShareStatusEnum.EXPIRED.name());
            shareMapper.updateById(shareDO);
            throw new BizException(BizCodeEnum.SHARE_EXPIRED);
        }

        if(shareDO.getShareStatus().equals(ShareStatusEnum.CANCELED.name())){
            log.info("分享已取消:{}",shareId);
            throw new BizException(BizCodeEnum.SHARE_CANCELED);
        }
        return shareDO;
    }

    /**
     * 分享校验码检验
     * @param req
     * @return
     */
    @Override
    public String checkShareCode(ShareCheckReq req) {
        ShareDO shareDO = checkShareStatus(req.getShareId());

        String shareCode = shareDO.getShareCode();

        if(shareCode==null){
            log.error("未填写分享码");
            throw new BizException(BizCodeEnum.SHARE_CODE_ILLEGAL);
        }

        if(shareCode.equals(req.getShareCode())){
            String shareToken = JwtUtil.geneShareJWT(shareDO.getId());
            return shareToken;
        }
        return null;
    }

    /**
     * 获取分享文件列表
     * @param shareId
     * @return
     */
    @Override
    public ShareDetailDTO detail(Long shareId) {
        //查询记录实体
        ShareDO shareDO = checkShareStatus(shareId);
        ShareDetailDTO shareDetailDTO = SpringBeanUtil.copyProperties(shareDO, ShareDetailDTO.class);

        //查询分享文件信息
        List<ShareFileDO> shareFiles = shareFileMapper.selectList(
                new QueryWrapper<ShareFileDO>().eq("share_id", shareId)
        );

        Set<Long> sharedIds = shareFiles.stream()
                .map(ShareFileDO::getAccountFileId)
                .collect(Collectors.toSet());

        List<AccountFileDTO> fileList = SpringBeanUtil.copyProperties(
                accountFileMapper.selectBatchIds(
                        shareFiles.stream()
                                .filter(file -> !sharedIds.contains(file.getParentAccountFileId()))
                                .map(ShareFileDO::getAccountFileId)
                                .toList()
                ),
                AccountFileDTO.class
        );

        shareDetailDTO.setFileDTOList(fileList);

        //查询分享者
        ShareAccountDTO shareAccountDTO = getShareAccount(shareDO.getAccountId());
        shareDetailDTO.setShareAccountDTO(shareAccountDTO);


        return shareDetailDTO;
    }

    /**
     * 查询分享文件信息
     * @param shareId
     * @return
     */
    private List<AccountFileDO> getShareFileInfo(Long shareId) {
        List<ShareFileDO> shareFileDOS = shareFileMapper.selectList(new QueryWrapper<ShareFileDO>().eq("share_id", shareId));
        List<Long> shareFileIdList = shareFileDOS.stream().map(ShareFileDO::getAccountFileId).toList();
        return accountFileMapper.selectBatchIds(shareFileIdList);
    }

    /**
     * 查询目标文件夹下的所有文件
     *
     * 检查分享链接状态
     * 查询分享ID是否在分享的文件列表中（需要获取分享文件列表的全部文件夹和子文件夹）
     * 分组后获取某个文件夹下面所有的子文件夹
     * 根据父文件夹ID获取子文件夹列表
     * @param req
     * @return
     */
    @Override
    public List<AccountFileDTO> listShareFile(ShareFileQueryReq req) {
        //检查分享链接状态
        ShareDO shareDO = checkShareStatus(req.getShareId());
        Long parentId = req.getParentId();

        //查询分享ID是否在分享的文件列表中
        checkShareIdOnStatus(shareDO.getId(),List.of(parentId));

        List<ShareFileDO> shareFileDOS = shareFileMapper.selectList(new QueryWrapper<ShareFileDO>()
                .eq("share_id", shareDO.getId())
                .eq("parent_account_file_id", parentId)
        );

        List<Long> fileIds = shareFileDOS.stream().map(ShareFileDO::getAccountFileId).toList();
        List<AccountFileDO> accountFileDOS = accountFileMapper.selectBatchIds(fileIds);

        return SpringBeanUtil.copyProperties(accountFileDOS, AccountFileDTO.class);

    }

    /**
     * 查询分享ID是否在分享的文件列表中
     * @param shareId
     * @param fileIds
     * @return
     */
    private List<AccountFileDO> checkShareIdOnStatus(Long shareId , List<Long> fileIds) {

        List<AccountFileDO> shareFileInfo = getShareFileInfo(shareId);

        Set<Long> allFileIdSet = shareFileInfo.stream().map(AccountFileDO::getId).collect(Collectors.toSet());

        if(!allFileIdSet.containsAll(fileIds)){
             log.error("分享id不存在");
             throw new BizException(BizCodeEnum.SHARE_NOT_EXIST);
        }

        return shareFileInfo;
    }

    /**
     * 文件转存
     *
     * 分享链接是否状态准确
     * 转存的文件是否是分享链接里面的文件
     * 目标文件夹是否是当前用户的
     * 获取转存的文件
     * 保存需要转存的文件列表（递归子文件）
     * 同步更新所有文件的accountId为当前用户的id
     * 计算存储空间大小，检查是否足够
     * 更新关联对象信息，存储文件映射关系
     * @param req
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transferShareFiles(ShareFileTransferReq req) {
        Long shareId = req.getShareId();
        //分享链接是否状态准确
        ShareDO shareDO = checkShareStatus(shareId);

        //转存文件是否是分享链接中的文件
        checkShareIdOnStatus(shareDO.getId(), req.getAccountFileIds());

        //目标文件夹是否是当前用户的
        AccountFileDO accountFileDO = accountFileMapper.selectOne(new QueryWrapper<AccountFileDO>()
                .eq("account_id", req.getAccountId())
                .eq("is_dir",FolderFlagEnum.YES.getCode())
                .eq("id", req.getParentId())
        );
        if(accountFileDO==null){
            log.error("目标文件夹不是当前用户的");
            throw new BizException(BizCodeEnum.FILE_TARGET_PARENT_ILLEGAL);
        }
        //获取需要转存的文件列表
        List<AccountFileDO> accountFileDOS = accountFileMapper.selectBatchIds(req.getAccountFileIds());
        //将对应的文件和他的文件夹重新设置id 存放在他的account_file表中
        List<AccountFileDO> batchTransferFileList = BatchCopyFileDOWithRecur(accountFileDOS, req.getParentId(),shareId);

        //批量修改用户id
        batchTransferFileList.forEach(file -> {
            file.setAccountId(req.getAccountId());
            accountFileService.processFileNameDuplicate(file);
        });

        long sum = batchTransferFileList.stream()
                .filter(file-> file.getIsDir().equals(FolderFlagEnum.NO.getCode()))
                .mapToLong(AccountFileDO::getFileSize).sum();


        boolean isCapacityEnough = accountFileService.checkAndUpdateCapacity(req.getAccountId(), sum);

        if(isCapacityEnough){
            log.info("存储空间充足，进行文件转存");
            accountFileMapper.insertFileBatch(batchTransferFileList);
        }else{
            log.error("存储空间不足");
            throw new BizException(BizCodeEnum.FILE_STORAGE_NOT_ENOUGH);
        }
    }

    /**
     * 将对应的文件和他的文件夹重新设置id 存放在他的account_file表中
     * @param prepareAccountFileDOS
     * @param parentId
     * @return
     */
    private List<AccountFileDO> BatchCopyFileDOWithRecur(List<AccountFileDO> prepareAccountFileDOS, Long parentId, Long shareId) {
        List<AccountFileDO> accountFileDOS = new ArrayList<>();
        prepareAccountFileDOS.forEach(accountFileDO -> {doCopyChildRecord(accountFileDOS, accountFileDO, parentId,shareId);});
        return accountFileDOS;
    }

    private void doCopyChildRecord(List<AccountFileDO> accountFileDOS, AccountFileDO accountFileDO, Long targetParentId, Long shareId) {
        Long oldId = accountFileDO.getId();

        accountFileDO.setParentId(targetParentId);
        accountFileDO.setId(IdUtil.getSnowflakeNextId());
        accountFileDO.setGmtCreate(null);
        accountFileDO.setGmtModified(null);

        accountFileDOS.add(accountFileDO);

        if (Objects.equals(accountFileDO.getIsDir(), FolderFlagEnum.YES.getCode())){
            List<AccountFileDO> childFileList =  findChildShareAccountFile(oldId, accountFileDO.getAccountId(),shareId);
            if (CollectionUtils.isEmpty(childFileList)){
                return;
            }else{
                childFileList.forEach(childFile -> doCopyChildRecord(accountFileDOS, childFile, accountFileDO.getId(),shareId));
            }
        }

    }

    private List<AccountFileDO> findChildShareAccountFile(Long oldId, Long accountId, Long shareId) {
        List<ShareFileDO> shareFileDOS = shareFileMapper.selectList(new QueryWrapper<ShareFileDO>()
                .eq("parent_account_file_id", oldId)
                .eq("share_id", shareId)
                .eq("account_id", accountId)
        );
        List<Long> fileIds = shareFileDOS.stream().map(ShareFileDO::getAccountFileId).toList();
        return accountFileMapper.selectBatchIds(fileIds);

    }
}
