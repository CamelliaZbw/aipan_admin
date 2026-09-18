package net.xdclass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.xdclass.controller.req.AccountLoginReq;
import net.xdclass.controller.req.AccountRegisterReq;
import net.xdclass.dto.AccountDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.AccountService;
import net.xdclass.util.JsonData;
import net.xdclass.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/account/v1")
@Tag(name = "用户模块", description = "用户注册、登录、头像上传、用户详情等接口")
public class AccountController {
    @Autowired
    private AccountService accountService;

    @Operation(summary = "用户注册", description = "通过手机号、用户名、密码进行注册")
    @PostMapping("register")
    public JsonData register(@RequestBody AccountRegisterReq req) {
        accountService.register(req);
        return JsonData.buildSuccess();
    }

    @Operation(summary = "头像上传", description = "上传用户头像文件，返回头像URL")
    @PostMapping("upload_avatar")
    public JsonData avatarUpload(@RequestParam("file") MultipartFile file) {
        String url = accountService.uploadAvatar(file);
        return JsonData.buildSuccess(url);
    }

    @Operation(summary = "用户登录", description = "通过手机号和密码登录，返回JWT Token")
    @PostMapping("login")
    public JsonData login(@RequestBody AccountLoginReq req) {
        AccountDTO accountDTO =  accountService.login(req);
        String token = JwtUtil.geneLoginJWT(accountDTO);
        return JsonData.buildSuccess(token);
    }

    @Operation(summary = "获取用户详情", description = "获取当前登录用户的详细信息，需要登录")
    @GetMapping("detail")
    public JsonData detail() {
        AccountDTO accountDTO = accountService.queryDetail(LoginInterceptor.threadLocal.get().getId());
        return JsonData.buildSuccess(accountDTO);
    }

    @Operation(summary = "测试接口", description = "测试拦截器是否生效")
    @PostMapping("test")
    public JsonData test() {
        return JsonData.buildSuccess("被拦截");
    }
}
