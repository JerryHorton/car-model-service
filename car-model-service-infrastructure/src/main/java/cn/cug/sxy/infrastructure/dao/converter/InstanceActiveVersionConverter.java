package cn.cug.sxy.infrastructure.dao.converter;

import cn.cug.sxy.domain.structure.model.entity.InstanceActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.InstanceCode;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;
import cn.cug.sxy.infrastructure.dao.po.InstanceActiveVersionPO;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例启用版本映射转换器
 * @Author Auto
 */
public class InstanceActiveVersionConverter {

    /**
     * PO转实体
     */
    public static InstanceActiveVersionEntity toEntity(InstanceActiveVersionPO po) {
        if (po == null) {
            return null;
        }
        return InstanceActiveVersionEntity.builder()
                .id(po.getId())
                .instanceCode(po.getInstanceCode() != null ? new InstanceCode(po.getInstanceCode()) : null)
                .activeInstanceId(po.getActiveInstanceId() != null ? new InstanceId(po.getActiveInstanceId()) : null)
                .activeVersion(po.getActiveVersion())
                .creator(po.getCreator())
                .createdTime(po.getCreatedTime())
                .updatedTime(po.getUpdatedTime())
                .build();
    }

    /**
     * 实体转PO
     */
    public static InstanceActiveVersionPO toPO(InstanceActiveVersionEntity entity) {
        if (entity == null) {
            return null;
        }
        InstanceActiveVersionPO po = new InstanceActiveVersionPO();
        po.setId(entity.getId());
        po.setInstanceCode(entity.getInstanceCode() != null ? entity.getInstanceCode().getCode() : null);
        po.setActiveInstanceId(entity.getActiveInstanceId() != null ? entity.getActiveInstanceId().getId() : null);
        po.setActiveVersion(entity.getActiveVersion());
        po.setCreator(entity.getCreator());
        po.setCreatedTime(entity.getCreatedTime());
        po.setUpdatedTime(entity.getUpdatedTime());
        return po;
    }

}

