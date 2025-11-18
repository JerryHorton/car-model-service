package cn.cug.sxy.domain.draft.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @version 1.0
 * @Date 2025/10/16 11:22
 * @Description 编辑会话状态值对象
 * @Author jerryhotton
 */

@Getter
@AllArgsConstructor
public enum EditSessionStatus {

    ACTIVE("ACTIVE", "活跃"),
    EXPIRED("EXPIRED", "过期"),
    ARCHIVED("ARCHIVED", "已归档");

    private final String code;
    private final String info;

    public static EditSessionStatus fromCode(String code) {
        switch (code) {
            case "ACTIVE":
                return ACTIVE;
            case "EXPIRED":
                return EXPIRED;
            case "ARCHIVED":
                return ARCHIVED;
            default:
                throw new IllegalArgumentException("Unknown code: " + code);
        }
    }

}
