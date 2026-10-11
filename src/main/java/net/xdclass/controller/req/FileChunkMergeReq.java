package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(name = "FileChunkMergeReq", description = "合并文件分片请求")
public class FileChunkMergeReq {

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "父文件夹id", example = "0")
    private Long parentId;

    @Schema(description = "文件唯一标识（md5）", example = "a1b2c3d4e5f6")
    private String identifier;
}
