package net.xdclass.controller;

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
public class RecycleController {
    @Autowired
    private  RecycleService recycleService;

    /**
     * 获取回收站列表
     * @return
     */
    @GetMapping("list")
    public JsonData list() {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        List<AccountFileDTO> list = recycleService.list(accountId);
        return JsonData.buildSuccess(list);
    }

    /**
     * 彻底删除回收站文件
     * @param req
     * @return
     */
    @PostMapping("delete")
    public JsonData delete(@RequestBody FileDelReq req) {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        recycleService.delete(req);
        return JsonData.buildSuccess("彻底删除");
    }

    /**
     * 恢复回收站的文件
     * @param req
     * @return
     */
    @PostMapping("restore")
    public JsonData restore(@RequestBody FileRecycleReq req) {
        req.setAccountId(LoginInterceptor.threadLocal.get().getId());
        recycleService.restoreFile(req);
        return JsonData.buildSuccess("恢复成功");
    }
}
