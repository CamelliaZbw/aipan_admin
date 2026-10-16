package net.xdclass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.xdclass.controller.req.FileDelReq;
import net.xdclass.controller.req.FileRecycleReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.RecycleService;
import net.xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("api/recycle/v1")
@Tag(name = "回收站模块", description = "回收站列表、彻底删除、恢复文件等接口")
public class RecycleController {
    @Autowired
    private  RecycleService recycleService;

    @Operation(summary = "获取回收站列表", description = "获取当前登录用户回收站中的文件列表，需要登录")
    @GetMapping("list")
    public JsonData list() {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        List<AccountFileDTO> list = recycleService.list(accountId);
        return JsonData.buildSuccess(list);
    }

    @Operation(summary = "彻底删除回收站文件", description = "从回收站中彻底删除选中的文件和文件夹，删除后不可恢复，需要登录")
    @PostMapping("delete")
    public JsonData delete(@RequestBody FileDelReq req) {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        recycleService.delete(req);
        return JsonData.buildSuccess("彻底删除");
    }

    @Operation(summary = "恢复回收站文件", description = "将回收站中选中的文件和文件夹恢复到原位置，需要登录")
    @PostMapping("restore")
    public JsonData restore(@RequestBody FileRecycleReq req) {
        req.setAccountId(LoginInterceptor.threadLocal.get().getId());
        recycleService.restoreFile(req);
        return JsonData.buildSuccess("恢复成功");
    }
}
