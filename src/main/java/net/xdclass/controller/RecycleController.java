package net.xdclass.controller;

import net.xdclass.dto.AccountFileDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.RecycleService;
import net.xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
