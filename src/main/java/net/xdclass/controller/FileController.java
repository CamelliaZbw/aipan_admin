package net.xdclass.controller;


import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.FileService;
import net.xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/file/v1")
public class FileController {
    @Autowired
    private AccountFileService accountFileService;

    /**
     * 获取文件列表
     */
    @GetMapping("list")
    public JsonData list(@RequestParam(value = "parent_id") Long parentId){
        Long acccountId = LoginInterceptor.threadLocal.get().getId();
        List<AccountFileDTO> accountFileDTOList = accountFileService.listFile(parentId, acccountId);
        return JsonData.buildSuccess(accountFileDTOList);
    }

    /**
     * 创建文件夹
     */
    @PostMapping("create_folder")
    public JsonData createFolder(@RequestBody FolderCreateReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        Long id = accountFileService.createFolder(req);
        return JsonData.buildSuccess(id);
    }
}
