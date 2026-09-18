package net.xdclass.controller;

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
public class AccountController {
    @Autowired
    private AccountService accountService;

    @PostMapping("register")
    public JsonData register(@RequestBody AccountRegisterReq req) {
        accountService.register(req);
        return JsonData.buildSuccess();
    }

    /**
     * 头像上传
     * @param file
     * @return
     */
    @PostMapping("upload_avatar")
    public JsonData avatarUpload(@RequestParam("file") MultipartFile file) {
        String url = accountService.uploadAvatar(file);
        return JsonData.buildSuccess(url);
    }

    /**
     *登录
     * @param req
     * @return
     */
    @PostMapping("login")
    public JsonData login(@RequestBody AccountLoginReq req) {
        AccountDTO accountDTO =  accountService.login(req);
        String token = JwtUtil.geneLoginJWT(accountDTO);
        return JsonData.buildSuccess(token);
    }

    @GetMapping("detail")
    public JsonData detail() {
        AccountDTO accountDTO = accountService.queryDetail(LoginInterceptor.threadLocal.get().getId());
        return JsonData.buildSuccess(accountDTO);
    }

    @PostMapping("test")
    public JsonData test() {
        return JsonData.buildSuccess("被拦截");
    }
}
