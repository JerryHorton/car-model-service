package cn.cug.sxy.infrastructure.dao.converter;

import cn.cug.sxy.domain.structure.model.entity.TemplateActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateCode;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;
import cn.cug.sxy.infrastructure.dao.po.TemplateActiveVersionPO;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 模板启用版本映射转换器
 * @Author Auto
 */
public class TemplateActiveVersionConverter {

    /**
     * PO转实体
     */
    public static TemplateActiveVersionEntity toEntity(TemplateActiveVersionPO po) {
        if (po == null) {
            return null;
        }
        return TemplateActiveVersionEntity.builder()
                .id(po.getId())
                .templateCode(po.getTemplateCode() != null ? new TemplateCode(po.getTemplateCode()) : null)
                .activeTemplateId(po.getActiveTemplateId() != null ? new TemplateId(po.getActiveTemplateId()) : null)
                .activeVersion(po.getActiveVersion())
                .creator(po.getCreator())
                .createdTime(po.getCreatedTime())
                .updatedTime(po.getUpdatedTime())
                .build();
    }

    /**
     * 实体转PO
     */
    public static TemplateActiveVersionPO toPO(TemplateActiveVersionEntity entity) {
        if (entity == null) {
            return null;
        }
        TemplateActiveVersionPO po = new TemplateActiveVersionPO();
        po.setId(entity.getId());
        po.setTemplateCode(entity.getTemplateCode() != null ? entity.getTemplateCode().getCode() : null);
        po.setActiveTemplateId(entity.getActiveTemplateId() != null ? entity.getActiveTemplateId().getId() : null);
        po.setActiveVersion(entity.getActiveVersion());
        po.setCreator(entity.getCreator());
        po.setCreatedTime(entity.getCreatedTime());
        po.setUpdatedTime(entity.getUpdatedTime());
        return po;
    }

}

