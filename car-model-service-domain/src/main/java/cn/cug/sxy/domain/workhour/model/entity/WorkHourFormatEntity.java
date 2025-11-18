package cn.cug.sxy.domain.workhour.model.entity;

import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.types.common.BaseEntity;
import cn.cug.sxy.types.enums.Status;
import lombok.*;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板实体
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatEntity extends BaseEntity {

    /**
     * 工时模板ID
     */
    private WorkHourFormatId id;
    /**
     * 工时代码
     */
    private WorkHourCode code;
    /**
     * 工时描述
     */
    private String description;
    /**
     * 工时类型
     */
    private WorkHourType type;

    /**
     * 创建工时模板
     */
    public static WorkHourFormatEntity create(
            WorkHourCode code,
            String description,
            WorkHourType type,
            String creator) {
        // 验证必填字段
        if (code == null) {
            throw new IllegalArgumentException("工时代码不能为空");
        }
        if (type == null) {
            throw new IllegalArgumentException("工时类型不能为空");
        }
        if (creator == null || creator.trim().isEmpty()) {
            throw new IllegalArgumentException("创建人不能为空");
        }

        return WorkHourFormatEntity.builder()
                .code(code)
                .description(description)
                .type(type)
                .status(Status.ENABLED)
                .editStatus(Status.NORMAL)
                .currentEditor(null)
                .creator(creator)
                .build();
    }

    /**
     * 更新工时模板信息
     */
    public void update(String code, String description, WorkHourType type, Status status) {
        if (code != null) {
            this.code = new WorkHourCode(code);
        }
        if (description != null) {
            this.description = description;
        }
        if (type != null) {
            this.type = type;
        }
        if (status != null) {
            this.setStatus(status);
        }
    }

    /**
     * 启用工时模板
     */
    public void enable() {
        this.setStatus(Status.ENABLED);
    }

    /**
     * 禁用工时模板
     */
    public void disable() {
        this.setStatus(Status.DISABLED);
    }

    /**
     * 删除工时模板
     */
    public void delete() {
        this.setStatus(Status.DELETED);
    }

}

