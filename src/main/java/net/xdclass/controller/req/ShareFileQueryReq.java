package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(name = "ShareFileQueryReq", description = "查询分享文件夹下的文件请求")
public class ShareFileQueryReq {

    @Schema(description = "分享id", example = "1", hidden = true)
    private Long shareId;

    /**
     * 进入的目标文件夹id
     */
    @Schema(description = "进入的目标文件夹id", example = "0")
    private Long parentId;
}
