package net.xdclass.service;

import net.xdclass.controller.req.ShareCancelReq;
import net.xdclass.controller.req.ShareCreateReq;
import net.xdclass.dto.ShareDTO;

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
}
