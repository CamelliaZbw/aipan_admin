package net.xdclass.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import net.xdclass.component.StoreEngine;
import net.xdclass.config.AccountConfig;
import net.xdclass.config.MinioConfig;
import net.xdclass.controller.req.AccountLoginReq;
import net.xdclass.controller.req.AccountRegisterReq;
import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountDTO;
import net.xdclass.dto.StorageDTO;
import net.xdclass.enums.AccountRoleEnum;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.exception.BizException;
import net.xdclass.mapper.AccountFileMapper;
import net.xdclass.mapper.AccountMapper;
import net.xdclass.mapper.StorageMapper;
import net.xdclass.model.AccountDO;
import net.xdclass.model.AccountFileDO;
import net.xdclass.model.StorageDO;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.AccountService;
import net.xdclass.util.CommonUtil;
import net.xdclass.util.SpringBeanUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@Slf4j
public class AccountServiceImpl implements AccountService {
    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private StorageMapper storageMapper;

    @Autowired
    private AccountFileService accountFileService;

    @Autowired
    private MinioConfig minioConfig;

    @Autowired
    private StoreEngine storeEngine;

    @Autowired
    private AccountFileMapper accountFileMapper;

    /**
     * 判断手机号是否重复
     * 对密码MD5
     * 插入数据库
     * 初始化操作
     * @param req
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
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

        //用户初始化空间设置
        StorageDO storageDO = new StorageDO();
        storageDO.setAccountId(accountDO.getId());
        storageDO.setUsedSize(0L);
        storageDO.setTotalSize(AccountConfig.DEFAULT_STORAGE_SIZE);
        storageMapper.insert(storageDO);

        //根目录设置
        FolderCreateReq folderCreateReq = FolderCreateReq.builder()
                .accountId(accountDO.getId())
                .parentId(AccountConfig.ROOT_PARENT_ID)
                .folderName(AccountConfig.ROOT_FOLDER_NAME)
                .build();

        accountFileService.createFolder(folderCreateReq);
    }

    /**
     * 头像上传
     * @param file
     * @return
     */
    @Override
    public String uploadAvatar(MultipartFile file) {
        String keyPath = CommonUtil.getFilePath(file.getOriginalFilename());
        storeEngine.upload(minioConfig.getAvatarBucketName(), keyPath, file);
        return minioConfig.getEndpoint()+"/"+minioConfig.getAvatarBucketName()+"/"+keyPath;
    }

    /**
     * 登录
     * @param req
     * @return
     */
    @Override
    public AccountDTO login(AccountLoginReq req) {
        //密码处理
        String pwd = DigestUtils.md5DigestAsHex((AccountConfig.ACCOUNT_SALT + req.getPassword()).getBytes());
        //创建queryWrapper用来查询对应的用户
        QueryWrapper<AccountDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("phone", req.getPhone());
        queryWrapper.eq("password", pwd);

        AccountDO accountDO = accountMapper.selectOne(queryWrapper);

        if(accountDO == null){
            throw new BizException(BizCodeEnum.ACCOUNT_PWD_ERROR);
        }
        return SpringBeanUtil.copyProperties(accountDO, AccountDTO.class);
    }

    /**
     * 获取用户信息
     * @param id
     * @return
     */
    @Override
    public AccountDTO queryDetail(Long id) {
        //通过id得到用户详情
        AccountDO accountDO = accountMapper.selectById(id);
        AccountDTO accountDTO = SpringBeanUtil.copyProperties(accountDO, AccountDTO.class);

        //获取对应的存储信息
        QueryWrapper<StorageDO> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("account_id", id);
        StorageDO storageDO = storageMapper.selectOne(queryWrapper);
        StorageDTO storageDTO = SpringBeanUtil.copyProperties(storageDO, StorageDTO.class);

        accountDTO.setStorageDTO(storageDTO);

        //获取根路径id
        AccountFileDO accountFileDO = accountFileMapper.selectOne(new QueryWrapper<AccountFileDO>()
                .eq("account_id", id)
                .eq("parent_id", AccountConfig.ROOT_PARENT_ID)
        );

        accountDTO.setRootFileId(accountFileDO.getFileId());
        accountDTO.setRootFileName(accountFileDO.getFileName());
        return accountDTO;
    }
}