package net.xdclass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.xdclass.controller.req.ShareCancelReq;
import net.xdclass.controller.req.ShareCreateReq;
import net.xdclass.dto.ShareDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.ShareService;
import net.xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/share/v1")
@Tag(name = "分享模块", description = "我的分享列表等接口")
public class ShareController {
    @Autowired
    private ShareService shareService;

    @Operation(summary = "获取我的分享列表", description = "获取当前登录用户的分享列表，按创建时间倒序排列，需要登录")
    @GetMapping("list")
    public JsonData list(){
        List<ShareDTO> list =  shareService.listShare();
        return JsonData.buildSuccess(list);
    }

    @PostMapping("create")
    public JsonData create(@RequestBody ShareCreateReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        ShareDTO shareDTO = shareService.createShare(req);
        return JsonData.buildSuccess(shareDTO);
    }

    @PostMapping("cancel")
    public JsonData cancel(@RequestBody ShareCancelReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        shareService.cancelShare(req);
        return JsonData.buildSuccess();
    }
}
