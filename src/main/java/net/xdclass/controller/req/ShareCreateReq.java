package net.xdclass.controller.req;

import lombok.*;

import java.util.List;

@Data
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ShareCreateReq {
    private Long accountId;
    /**
     * 1-7天
     * 2-30天
     * 0-永久
     */
    private Integer shareDayType;
    /**
     * 分享名称
     */
    private String shareName;
    /**
     * 是否需要提取码
     */
    private String shareType;

    private List<Long> fileIds;
}
