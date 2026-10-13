package net.xdclass.controller.req;

import lombok.Data;

import java.util.List;

@Data
public class ShareFileTransferReq {
    private Long shareId;
    private Long accountId;
    private List<Long> accountFileIds;
    private Long parentId;

}
