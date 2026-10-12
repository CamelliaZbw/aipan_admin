package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

@Data
@Slf4j
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
@Schema(name = "ShareCancelReq", description = "取消分享请求")
public class ShareCancelReq {

    @Schema(description = "用户id", example = "1", hidden = true)
    private Long accountId;

    @Schema(description = "分享id列表")
    private List<Long> shareIds;
}
