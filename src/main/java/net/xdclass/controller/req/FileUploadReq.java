package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.MultipartFile;

@Data
@Slf4j
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
@Schema(name = "FileUploadReq", description = "文件上传请求")
public class FileUploadReq {

    @Schema(description = "文件名", example = "report.pdf")
    private String filename;

    @Schema(description = "文件唯一标识", example = "a1b2c3d4e5f6")
    private String identifier;

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "父文件夹id", example = "0")
    private Long parentId;

    @Schema(description = "文件大小（字节）", example = "1048576")
    private Long fileSize;

    @Schema(description = "文件")
    private MultipartFile file;
}
