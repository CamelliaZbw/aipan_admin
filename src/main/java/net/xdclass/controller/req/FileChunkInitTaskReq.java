package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

@Data
@Accessors(chain = true)
@Schema(name = "FileChunkInitTaskReq", description = "初始化文件分片上传任务请求")
public class FileChunkInitTaskReq {

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "文件名", example = "report.pdf")
    private String filename;

    @Schema(description = "文件唯一标识（md5）", example = "a1b2c3d4e5f6")
    private String identifier;

    @Schema(description = "文件总大小（byte）", example = "1048576")
    private Long totalSize;

    @Schema(description = "每个分片大小（byte）", example = "5242880")
    private Long chunkSize;
}
