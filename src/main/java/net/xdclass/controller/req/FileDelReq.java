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
@Schema(name = "FileDelReq", description = "文件删除请求")
public class FileDelReq {

    @Schema(description = "用户id", example = "1")
    private Long accountId;

    @Schema(description = "文件id列表")
    private List<Long> fileIds;

}
