package cn.cug.sxy.types.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @version 1.0
 * @Date 2025/7/28 15:29
 * @Description 状态枚举
 * @Author jerryhotton
 */

@Getter
@AllArgsConstructor
public enum Status {

    ENABLED("ENABLED", "启用"),
    DISABLED("DISABLED", "禁用"),
    DELETED("DELETED", "删除"),
    NORMAL("NORMAL", "正常"),
    EDITING("EDITING", "编辑中"),
    DRAFT("DRAFT", "草稿"),
    ;

    private final String code;
    private final String info;

    public static Status fromCode(String code) {
        return switch (code) {
            case "ENABLED" -> ENABLED;
            case "DISABLED" -> DISABLED;
            case "DELETED" -> DELETED;
            case "NORMAL" -> NORMAL;
            case "EDITING" -> EDITING;
            case "DRAFT" -> DRAFT;
            default -> throw new IllegalArgumentException("Invalid Status code: " + code);
        };
    }

}
