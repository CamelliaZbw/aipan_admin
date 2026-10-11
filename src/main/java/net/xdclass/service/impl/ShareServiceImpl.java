package net.xdclass.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.config.AccountConfig;
import net.xdclass.controller.req.ShareCancelReq;
import net.xdclass.controller.req.ShareCreateReq;
import net.xdclass.dto.ShareDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.enums.ShareDayTypeEnum;
import net.xdclass.enums.ShareStatusEnum;
import net.xdclass.enums.ShareTypeEnum;
import net.xdclass.exception.BizException;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.mapper.ShareFileMapper;
import net.xdclass.mapper.ShareMapper;
import net.xdclass.model.ShareDO;
import net.xdclass.model.ShareFileDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.ShareService;
import net.xdclass.util.SpringBeanUtil;
import org.apache.commons.lang3.RandomStringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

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
        accountFileService.checkFileIdLegal(fileIds, req.getAccountId());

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
        if(ShareDayTypeEnum.PERMANENT.equals(shareDayType)){
            shareDO.setShareEndTime(
                    Date.from(LocalDate.of(9999,12,31)
                            .atStartOfDay(ZoneId.systemDefault()).toInstant())
            );
        }else{
            shareDO.setShareEndTime(new Date(System.currentTimeMillis()+shareDays*24*60*60*1000));
        }
        //设置提取码
        if(shareDO.getShareType().equals(ShareTypeEnum.NEED_CODE.name())){
            //生成提取码 六位
            String code = RandomStringUtils.randomAlphabetic(6).toUpperCase();
            shareDO.setShareCode(code);

        }
        shareMapper.insert(shareDO);

        //3.生成分享详情和持久化数据库
        List<ShareFileDO> shareFileDOS = new ArrayList<>();
        fileIds.forEach(fileId -> {
            ShareFileDO shareFileDO = ShareFileDO.builder()
                    .shareId(shareId)
                    .id(IdUtil.getSnowflakeNextId())
                    .accountId(req.getAccountId())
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
}
