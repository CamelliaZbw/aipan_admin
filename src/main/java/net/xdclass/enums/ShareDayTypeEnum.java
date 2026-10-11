package net.xdclass.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ShareDayTypeEnum {
    PERMANENT(0,0),

    SEVEN_DAY(1,7),

    THIRTY_DAY(2,30);

    private Integer dayType;

    private Integer days;

    //根据类型获取对应的天数
    public static Integer getDayByType(Integer dayType) {
        for (ShareDayTypeEnum shareDayTypeEnum : ShareDayTypeEnum.values()) {
            if (shareDayTypeEnum.getDayType().equals(dayType)) {
                return shareDayTypeEnum.getDays();
            }
        }
        return SEVEN_DAY.days ;
    }
}
