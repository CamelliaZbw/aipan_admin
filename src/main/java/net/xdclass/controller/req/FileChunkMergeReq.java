package net.xdclass.controller.req;

import lombok.Data;

@Data
public class FileChunkMergeReq {
    private Long accountId;
    private Long parentId;
    private String identifier;
}
