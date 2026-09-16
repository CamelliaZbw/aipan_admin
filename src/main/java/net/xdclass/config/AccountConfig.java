package net.xdclass.config;

import org.springframework.context.annotation.Configuration;

@Configuration
public class AccountConfig {
    /**
     * 密码用盐
     */
    public static final String ACCOUNT_SALT = "aipan_zbw";
}
