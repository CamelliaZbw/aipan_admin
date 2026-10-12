package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

import java.util.List;

@Data
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Schema(name = "ShareCreateReq", description = "创建分享请求")
public class ShareCreateReq {

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "分享有效期（0-永久, 1-7天, 2-30天）", example = "1")
    private Integer shareDayType;

    @Schema(description = "分享名称", example = "我的分享")
    private String shareName;

    @Schema(description = "分享类型（NO_CODE没有提取码, NEED_CODE有提取码）", example = "NO_CODE")
    private String shareType;

    @Schema(description = "文件id列表")
    private List<Long> fileIds;
}
