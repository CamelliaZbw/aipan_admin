package net.xdclass.controller;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.xdclass.controller.req.FileUpdateReq;
import net.xdclass.controller.req.FolderCreateReq;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.FolderTreeNodeDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.AccountFileService;
import net.xdclass.util.JsonData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/file/v1")
@Tag(name = "文件模块", description = "文件列表、文件夹创建、文件重命名等接口")
public class AccountFileController {
    @Autowired
    private AccountFileService accountFileService;

    @Operation(summary = "获取文件列表", description = "根据父文件夹ID获取当前用户下的文件列表")
    @GetMapping("list")
    public JsonData list(@RequestParam(value = "parent_id") Long parentId){
        Long acccountId = LoginInterceptor.threadLocal.get().getId();
        List<AccountFileDTO> accountFileDTOList = accountFileService.listFile(parentId, acccountId);
        return JsonData.buildSuccess(accountFileDTOList);
    }

    @Operation(summary = "创建文件夹", description = "在指定父文件夹下创建新文件夹")
    @PostMapping("create_folder")
    public JsonData createFolder(@RequestBody FolderCreateReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        Long id = accountFileService.createFolder(req);
        return JsonData.buildSuccess(id);
    }

    @Operation(summary = "文件重命名", description = "对指定文件进行重命名操作")
    @PostMapping("rename_file")
    public JsonData renameFile (@RequestBody FileUpdateReq req) {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        accountFileService.rename(req);
        return JsonData.buildSuccess("重命名成功");
    }

    /**
     * 文件树接口
     */
    @GetMapping("/folder/tree")
    public JsonData folderTree(){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        List<FolderTreeNodeDTO> list = accountFileService.folderTree(accountId);
        return JsonData.buildSuccess(list);
    }
}
