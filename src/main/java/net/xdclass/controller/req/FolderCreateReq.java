package net.xdclass.controller.req;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FolderCreateReq {
    /**
     * 根文件夹名称
     */
    private String folderName;

    /**
     * 所属用户id
     */
    private Long accountId;

    /**
     * 父文件夹id
     */
    private Long parentId;
}
