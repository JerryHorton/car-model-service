package cn.cug.sxy.infrastructure.dao.converter;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.infrastructure.dao.po.EditDraftPO;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/9/16 16:14
 * @Description 编辑草稿转换器
 * @Author jerryhotton
 */

public class EditDraftConverter {

    /**
     * 草稿实体转换为草稿PO
     *
     * @param entity 草稿实体
     * @return 草稿PO
     */
    public static EditDraftPO toPO(EditDraftEntity entity) {
        if (entity == null) {
            return null;
        }
        EditDraftPO po = new EditDraftPO();
        po.setId(entity.getId());
        po.setScopeId(entity.getScopeId());
        po.setSessionId(entity.getSessionId());
        po.setBizType(entity.getBizType());
        po.setOperator(entity.getOperator());
        po.setOpType(entity.getOpType());
        po.setTargetId(entity.getTargetId());
        po.setSeqNo(entity.getSeqNo());
        po.setNewContent(entity.getNewContent());
        po.setStatus(entity.getStatus());
        po.setRemark(entity.getRemark());
        po.setCreatedTime(entity.getCreatedTime());

        return po;
    }

    /**
     * 草稿PO转换为草稿实体
     *
     * @param po 草稿PO
     * @return 草稿实体
     */
    public static EditDraftEntity toEntity(EditDraftPO po) {
        if (po == null) {
            return null;
        }

        return EditDraftEntity.builder()
                .id(po.getId())
                .scopeId(po.getScopeId())
                .sessionId(po.getSessionId())
                .bizType(po.getBizType())
                .operator(po.getOperator())
                .opType(po.getOpType())
                .targetId(po.getTargetId())
                .seqNo(po.getSeqNo())
                .newContent(po.getNewContent())
                .status(po.getStatus())
                .remark(po.getRemark())
                .createdTime(po.getCreatedTime())
                .build();
    }

    /**
     * 草稿PO列表转换为草稿实体列表
     *
     * @param poList 草稿PO列表
     * @return 草稿实体列表
     */
    public static List<EditDraftEntity> toEntityList(List<EditDraftPO> poList) {
        if (CollectionUtils.isEmpty(poList)) {
            return Collections.emptyList();
        }

        return poList.stream()
                .map(EditDraftConverter::toEntity)
                .collect(Collectors.toList());
    }

    /**
     * 草稿实体列表转换为草稿PO列表
     *
     * @param entityList 草稿实体列表
     * @return 草稿PO列表
     */
    public static List<EditDraftPO> toPOList(List<EditDraftEntity> entityList) {
        if (CollectionUtils.isEmpty(entityList)) {
            return Collections.emptyList();
        }

        return entityList.stream()
                .map(EditDraftConverter::toPO)
                .collect(Collectors.toList());
    }


}
