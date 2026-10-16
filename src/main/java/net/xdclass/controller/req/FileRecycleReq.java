package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(name = "FileRecycleReq", description = "回收站文件恢复请求")
public class FileRecycleReq {

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "文件id列表")
    private List<Long> fileIds;
}
