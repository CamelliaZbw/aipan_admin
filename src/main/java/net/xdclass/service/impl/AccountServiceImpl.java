package net.xdclass.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.component.StoreEngine;
import net.xdclass.config.AccountConfig;
import net.xdclass.config.MinioConfig;
import net.xdclass.controller.req.AccountRegisterReq;
import net.xdclass.enums.AccountRoleEnum;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.AccountMapper;
import net.xdclass.model.AccountDO;
import net.xdclass.service.AccountService;
import net.xdclass.util.CommonUtil;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@Slf4j
public class AccountServiceImpl implements AccountService {
    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private MinioConfig minioConfig;

    @Autowired
    private StoreEngine storeEngine;

    /**
     * 判断手机号是否重复
     * 对密码MD5
     * 插入数据库
     * 初始化操作
     * @param req
     */
    @Override
    public void register(AccountRegisterReq req) {
        List<AccountDO> phone = accountMapper.selectList(new QueryWrapper<AccountDO>().eq("phone", req.getPhone()));
        if(!phone.isEmpty()){
            throw new BizException(BizCodeEnum.ACCOUNT_REPEAT);
        }

        AccountDO accountDO = SpringBeanUtil.copyProperties(req, AccountDO.class);

        String pwd = DigestUtils.md5DigestAsHex((AccountConfig.ACCOUNT_SALT + req.getPassword()).getBytes());
        accountDO.setPassword(pwd);
        accountDO.setRole(AccountRoleEnum.COMMON.name());

        accountMapper.insert(accountDO);
        //TODO
    }

    @Override
    public String uploadAvatar(MultipartFile file) {
        String keyPath = CommonUtil.getFilePath(file.getOriginalFilename());
        storeEngine.upload(minioConfig.getAvatarBucketName(), keyPath, file);
        return minioConfig.getEndpoint()+"/"+minioConfig.getAvatarBucketName()+"/"+keyPath;
    }
}
