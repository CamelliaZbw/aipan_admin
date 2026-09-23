package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Data
@Slf4j
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(name = "FileBatchReq", description = "文件批量操作请求")
public class FileBatchReq {

    @Schema(description = "用户id", example = "1")
    private Long accountId;

    @Schema(description = "目标父文件夹id", example = "0")
    private Long targetParentId;

    @Schema(description = "文件id列表")
    private List<Long> fileIds;

}
