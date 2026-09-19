package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Data
@Slf4j
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Schema(name = "FileUpdateReq", description = "文件更新请求")
public class FileUpdateReq {

    @Schema(description = "用户id", example = "1")
    private Long accountId;

    @Schema(description = "新的文件名称", example = "新文件名.txt")
    private String newFilename;

    @Schema(description = "文件id", example = "1")
    private Long fileId;

}
