package net.xdclass.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import net.xdclass.annotation.ShareCodeCheck;
import net.xdclass.aspect.ShareCodeAspect;
import net.xdclass.controller.req.*;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.ShareDTO;
import net.xdclass.dto.ShareDetailDTO;
import net.xdclass.dto.ShareSimpleDTO;
import net.xdclass.enums.BizCodeEnum;
import net.xdclass.exception.BizException;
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

    @Operation(summary = "创建分享", description = "对选中的文件创建分享链接，可设置分享名称、有效期和是否需要提取码，需要登录")
    @PostMapping("create")
    public JsonData create(@RequestBody ShareCreateReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        ShareDTO shareDTO = shareService.createShare(req);
        return JsonData.buildSuccess(shareDTO);
    }

    @Operation(summary = "取消分享", description = "批量取消当前用户已创建的分享，需要登录")
    @PostMapping("cancel")
    public JsonData cancel(@RequestBody ShareCancelReq req){
        Long accountId = LoginInterceptor.threadLocal.get().getId();
        req.setAccountId(accountId);
        shareService.cancelShare(req);
        return JsonData.buildSuccess("取消成功");
    }

    /**
     * 访问分享接口
     * 一 不要校验码 一并返回对应的token
     * 二 要校验码 调用对应的借口校验 再返回token
     */
    @Operation(summary = "访问分享", description = "根据分享id访问分享链接，返回分享基本信息；无需提取码的分享会直接返回分享token")
    @GetMapping("visit")
    public JsonData visit(@RequestParam("shareId") Long shareId){
         ShareSimpleDTO shareSimpleDTO = shareService.simpleDetail(shareId);
         return JsonData.buildSuccess(shareSimpleDTO);
    }

    /**
     * 校验分享吗
     * @param req
     * @return
     */
    @Operation(summary = "校验分享提取码", description = "校验分享提取码，校验通过后返回分享token")
    @GetMapping("check_share_code")
    public JsonData checkShareCode(@RequestBody ShareCheckReq req){
        String shareToken = shareService.checkShareCode(req);

        if(shareToken == null){
            throw new BizException(BizCodeEnum.SHARE_NOT_EXIST);
        }
        return JsonData.buildSuccess(shareToken);
    }

    @Operation(summary = "获取分享详情", description = "根据分享token获取分享的详细信息，需要携带分享token")
    @GetMapping("detail")
    @ShareCodeCheck
    public JsonData detail(){
        ShareDetailDTO shareDetailDTO = shareService.detail(ShareCodeAspect.get());
        return JsonData.buildSuccess(shareDetailDTO);
    }

    @Operation(summary = "获取分享文件夹下的文件列表", description = "查看分享中指定文件夹下的文件列表，需要携带分享token")
    @GetMapping("list_share_file")
    @ShareCodeCheck
    public JsonData listShareFile(@RequestBody ShareFileQueryReq req){
        req.setShareId(ShareCodeAspect.get());
        List<AccountFileDTO> list = shareService.listShareFile(req);
        return JsonData.buildSuccess(list);
    }

    /**
     * 文件转存
     * @param req
     * @return
     */
    @Operation(summary = "文件转存", description = "将分享中的文件转存到当前登录用户指定的文件夹，需要携带分享token且需要登录")
    @PostMapping("transfer")
    @ShareCodeCheck
    public JsonData save(@RequestBody ShareFileTransferReq req){
        req.setAccountId(LoginInterceptor.threadLocal.get().getId());
        req.setShareId(ShareCodeAspect.get());
        shareService.transferShareFiles(req);
        return JsonData.buildSuccess("转存成功");
    }
}
