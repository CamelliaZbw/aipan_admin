package net.xdclass.config;

import org.springframework.context.annotation.Configuration;

@Configuration
public class AccountConfig {
    /**
     * 密码用盐
     */
    public static final String ACCOUNT_SALT = "aipan_zbw";

    /**
     * 默认存储空间大小
     */
    public static final Long DEFAULT_STORAGE_SIZE = 1024*1024 * 100L;

    /**
     * 根文件夹名称
     */
    public static final String ROOT_FOLDER_NAME = "全部文件";

    /**
     * 根文件夹父id
     */
    public static final Long ROOT_PARENT_ID = 0L;

    /**
     * 网盘前端地址
     */
    public static final String PAN_FRONT_ADMIN_SHARE_API = "127.0.0.1:9999/share/";
}
