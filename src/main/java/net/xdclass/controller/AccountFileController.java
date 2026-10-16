package net.xdclass.controller;


import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.xdclass.controller.req.*;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.FileChunkDTO;
import net.xdclass.dto.FileDownlowdDTO;
import net.xdclass.dto.FolderTreeNodeDTO;
import net.xdclass.interceptor.LoginInterceptor;
import net.xdclass.service.AccountFileService;
import net.xdclass.service.FileChunkService;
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

    @Autowired
    private FileChunkService fileChunkService;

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

    @Operation(summary = "获取文件树", description = "获取当前用户的文件夹树结构")
    @GetMapping("/folder/tree")
    public JsonData folderTree(){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        List<FolderTreeNodeDTO> list = accountFileService.folderTree(accountId);
        return JsonData.buildSuccess(list);
    }

    @Operation(summary = "小文件上传", description = "上传小文件到指定文件夹")
    @PostMapping("upload")
    public JsonData upload(FileUploadReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        accountFileService.upload(req);
        return JsonData.buildSuccess("上传成功");
    }

    @Operation(summary = "文件夹移动", description = "批量移动文件到指定文件夹")
    @PostMapping("move_batch")
    public JsonData moveFolder(@RequestBody  FileBatchReq req){
       Long accountId = LoginInterceptor.threadLocal.get().getId();
       req.setAccountId(accountId);
       accountFileService.moveBatch(req);
       return JsonData.buildSuccess("移动成功");
    }

    @Operation(summary = "批量文件删除", description = "批量删除选中的文件和文件夹")
    @PostMapping("del_batch")
    public JsonData delBatch(@RequestBody FileDelReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        accountFileService.delBatch(req);
        return JsonData.buildSuccess("删除成功");
    }

    @Operation(summary = "批量文件复制", description = "批量复制文件到指定文件夹")
    @PostMapping("copy_batch")
    public JsonData copyBatch(@RequestBody FileBatchReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        accountFileService.copyBatch(req);
        return JsonData.buildSuccess("复制成功");
    }

    @Operation(summary = "文件秒传", description = "快速上传文件")
    @PostMapping("second_upload")
    public JsonData secondUpload(@RequestBody FileSecondUploadReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        Boolean flog = accountFileService.secondUpload(req);
        return JsonData.buildSuccess(flog);
    }

    @Operation(summary = "初始化文件分片上传任务", description = "初始化文件分片上传任务")
    @PostMapping("init_file_chunk_task")
    public JsonData initFileChunkTask(@RequestBody FileChunkInitTaskReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        FileChunkDTO fileChunkDTO = fileChunkService.initFileChunkTask(req);
        return JsonData.buildSuccess(fileChunkDTO);
    }

    /**
     * @param identifier 大文件的唯一标识
     * @param partNumber 分片编号
     * @return
     */
    @Operation(summary = "获取文件分片上传地址", description = "获取文件分片上传地址")
    @GetMapping("get_file_chunk_upload_url/{identifier}/{partNumber}")
    public JsonData getFileChunkUploadUrl(@PathVariable("identifier") String identifier
            , @PathVariable("partNumber") int partNumber){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        String uploadUrl = fileChunkService.genPreSignUploadUrl(accountId, identifier, partNumber);
        return JsonData.buildSuccess(uploadUrl);
    }

    @Operation(summary = "合并文件分片", description = "合并文件分片")
    @PutMapping("merge_file_chunk")
    public JsonData mergeFileChunk(@RequestBody FileChunkMergeReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        fileChunkService.mergeFileChunk(req);
        return JsonData.buildSuccess("合并成功");
    }

    @Operation(summary = "获取文件分片上传进度", description = "获取文件分片上传进度")
    @GetMapping("/chunk_upload_progress/{identifier}")
    public JsonData chunkUploadProgress(@PathVariable("identifier") String identifier){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        FileChunkDTO fileChunkDTO = fileChunkService.listFileChunk(accountId,identifier);
        return JsonData.buildSuccess(fileChunkDTO);
    }

    @GetMapping("search")
    public JsonData search(@RequestParam("search") String search) {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        List<AccountFileDTO> accountFileDTOList = accountFileService.search(accountId,search);
        return JsonData.buildSuccess(accountFileDTOList);
    }

    @GetMapping("batch_download_url")
    public JsonData batchDownloadUrl(@RequestBody FileDownloadReq req) {
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        List<FileDownlowdDTO> fileDownlowdDTOS = accountFileService.batchDownloadUrl(req);
        return JsonData.buildSuccess(fileDownlowdDTOS);
    }
}
