package net.xdclass.service;

import net.xdclass.controller.req.*;
import net.xdclass.dto.AccountFileDTO;
import net.xdclass.dto.ShareDTO;
import net.xdclass.dto.ShareDetailDTO;
import net.xdclass.dto.ShareSimpleDTO;

import java.util.List;

public interface ShareService {
    /**
     * 获取我的分享列表
     * @return
     */
    List<ShareDTO> listShare();

    /**、
     * 生成分享链接
     * @param req
     * @return
     */
    ShareDTO createShare(ShareCreateReq req);

    /**
     * 取消分享
     * @param req
     */
    void cancelShare(ShareCancelReq req);

    /**
     * 分享访问
     * @param shareId
     * @return
     */
    ShareSimpleDTO simpleDetail(Long shareId);

    /**
     * 校验分享码
     * @param req
     * @return
     */
    String checkShareCode(ShareCheckReq req);

    /**
     * 获取分享文件列表
     * @param shareId
     * @return
     */
    ShareDetailDTO detail(Long shareId);

    /**
     * 获取文件夹下的所有文件
     * @param req
     * @return
     */
    List<AccountFileDTO> listShareFile(ShareFileQueryReq req);

    /**
     * 文件转存
     * @param req
     */
    void transferShareFiles(ShareFileTransferReq req);
}
