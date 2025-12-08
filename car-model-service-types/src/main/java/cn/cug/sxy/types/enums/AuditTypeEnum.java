package cn.cug.sxy.types.enums;

import lombok.Getter;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核类型枚举
 * @Author Auto
 */
@Getter
public enum AuditTypeEnum {

    CAR_SERIES("car_series", "car"),                    // 车系
    CAR_MODEL("car_model", "car"),                      // 车型
    PART_CATALOG_TEMPLATE_STRUCTURE("part_catalog_template_structure", "car"),    // 结构树模板
    PART_CATALOG_INSTANCE_STRUCTURE("part_catalog_instance_structure", "car"),  // 结构树实例
    ;

    private final String typeName;  // 审核类型 key
    private final String tag;       // RocketMQ Tag，用于消息路由

    AuditTypeEnum(String typeName, String tag) {
        this.typeName = typeName;
        this.tag = tag;
    }

    public static AuditTypeEnum of(String typeName) {
        for (AuditTypeEnum auditTypeEnum : AuditTypeEnum.values()) {
            if (auditTypeEnum.getTypeName().equals(typeName)) {
                return auditTypeEnum;
            }
        }
        throw new IllegalArgumentException("typeName not found: " + typeName);
    }

}

