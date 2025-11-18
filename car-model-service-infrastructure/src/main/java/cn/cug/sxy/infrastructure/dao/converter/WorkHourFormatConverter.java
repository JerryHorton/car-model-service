package cn.cug.sxy.infrastructure.dao.converter;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.infrastructure.dao.po.WorkHourFormatPO;
import cn.cug.sxy.types.enums.Status;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板转换器
 * @Author jerryhotton
 */

public class WorkHourFormatConverter {

    /**
     * 实体转PO
     */
    public static WorkHourFormatPO toPO(WorkHourFormatEntity entity) {
        if (entity == null) {
            return null;
        }
        WorkHourFormatPO po = new WorkHourFormatPO();
        po.setId(entity.getId() != null ? entity.getId().getId() : null);
        po.setCode(entity.getCode() != null ? entity.getCode().getCode() : null);
        po.setDescription(entity.getDescription());
        po.setType(entity.getType() != null ? entity.getType().getCode() : null);
        po.setStatus(entity.getStatus() != null ? entity.getStatus().getCode() : null);
        po.setCreator(entity.getCreator());
        po.setCurrentEditor(entity.getCurrentEditor());
        po.setEditStatus(entity.getEditStatus() != null ? entity.getEditStatus().getCode() : null);
        return po;
    }

    /**
     * PO转实体
     */
    public static WorkHourFormatEntity toEntity(WorkHourFormatPO po) {
        if (po == null) {
            return null;
        }
        return WorkHourFormatEntity.builder()
                .id(po.getId() != null ? new WorkHourFormatId(po.getId()) : null)
                .code(po.getCode() != null ? new WorkHourCode(po.getCode()) : null)
                .description(po.getDescription())
                .type(po.getType() != null ? WorkHourType.fromCode(po.getType()) : null)
                .status(po.getStatus() != null ? Status.fromCode(po.getStatus()) : null)
                .creator(po.getCreator())
                .currentEditor(po.getCurrentEditor())
                .editStatus(po.getEditStatus() != null ? Status.fromCode(po.getEditStatus()) : null)
                .createdTime(po.getCreatedTime())
                .updatedTime(po.getUpdatedTime())
                .build();
    }

}

