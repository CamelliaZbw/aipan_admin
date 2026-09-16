package net.xdclass.controller.req;

import lombok.Data;

@Data
public class AccountRegisterReq {
    /**
     * 用户名
     */
    private String username;

    /**
     * 密码
     */
    private String password;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 头像
     */
    private String avatarUrl;
}
