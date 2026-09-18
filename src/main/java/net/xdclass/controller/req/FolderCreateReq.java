package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(name = "FolderCreateReq", description = "创建文件夹请求")
public class FolderCreateReq {

    @Schema(description = "文件夹名称", example = "我的文档")
    private String folderName;

    @Schema(description = "所属用户id", example = "1")
    private Long accountId;

    @Schema(description = "父文件夹id", example = "0")
    private Long parentId;
}
