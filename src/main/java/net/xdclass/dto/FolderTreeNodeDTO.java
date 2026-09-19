package net.xdclass.dto;

import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FolderTreeNodeDTO {
    /**
     * 文件夹id
     */
    private Long id;

    /**
     * 父文件夹id
     */
    private Long parentId;

    /**
     * 文件夹名称
     */
    private String label;

    /**
     * 子文件夹列表
     */
    private List<FolderTreeNodeDTO> children = new ArrayList<>();
}
