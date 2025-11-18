package cn.cug.sxy.domain.series.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @version 1.0
 * @Date 2025/7/21 19:10
 * @Description 动力类型枚举
 * @Author jerryhotton
 */

@Getter
@AllArgsConstructor
public enum PowerType {

    GASOLINE("GASOLINE", "汽油"),
    DIESEL("DIESEL", "柴油"),
    HYBRID("HYBRID", "混合动力"),
    ELECTRIC("ELECTRIC", "纯电动");

    private final String code;
    private final String info;

    public static PowerType fromCode(String code) {
        switch (code) {
            case "GASOLINE":
                return GASOLINE;
            case "DIESEL":
                return DIESEL;
            case " HYBRID":
                return HYBRID;
            case "ELECTRIC":
                return ELECTRIC;
            default:
                throw new IllegalArgumentException("Invalid PowerType code: " + code);
        }
    }

}
