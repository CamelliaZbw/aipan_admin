package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(name = "AccountRegisterReq", description = "用户注册请求")
public class AccountRegisterReq {

    @Schema(description = "用户名", example = "zbw")
    private String username;

    @Schema(description = "密码", example = "123456")
    private String password;

    @Schema(description = "手机号", example = "13800138000")
    private String phone;

    @Schema(description = "头像URL")
    private String avatarUrl;
}
