package net.xdclass.controller.req;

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
public class FileBatchReq {
    /**
     * 用户id
     */
    private Long accountId;

    /**
     * 传入的父id
     */
    private Long targetParentId;

    /**
     * 对应的文件id
     */
    private List<Long> fileIds;

}
