package net.xdclass.controller.req;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Data
@Slf4j
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Accessors(chain = true)
@Schema(name = "ShareCheckReq", description = "校验分享提取码请求")
public class ShareCheckReq {

    @Schema(description = "分享提取码", example = "1234")
    private String shareCode;

    @Schema(description = "分享id", example = "1")
    private Long shareId;
}
