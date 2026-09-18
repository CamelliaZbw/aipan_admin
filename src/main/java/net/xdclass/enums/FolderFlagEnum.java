package net.xdclass.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum FolderFlagEnum {
    /**
     * 文件
     */
    NO(0),

    /**
     * 文件夹
     */
    YES(1);

    private final Integer code;
}
