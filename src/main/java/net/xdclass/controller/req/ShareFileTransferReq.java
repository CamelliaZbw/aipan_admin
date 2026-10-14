package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(name = "ShareFileTransferReq", description = "文件转存请求")
public class ShareFileTransferReq {

    @Schema(description = "分享id", example = "1", hidden = true)
    private Long shareId;

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "要转存的文件id列表")
    private List<Long> accountFileIds;

    @Schema(description = "转存到的目标父文件夹id", example = "0")
    private Long parentId;

}
