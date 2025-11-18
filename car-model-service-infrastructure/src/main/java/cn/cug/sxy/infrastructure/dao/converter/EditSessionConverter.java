package cn.cug.sxy.infrastructure.dao.converter;

import cn.cug.sxy.domain.draft.model.entity.EditSessionEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditSessionStatus;
import cn.cug.sxy.infrastructure.dao.po.EditSessionPO;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/9/16 15:14
 * @Description 编辑会话转换器
 * @Author jerryhotton
 */

public class EditSessionConverter {

    /**
     * 编辑会话实体转换为持久化对象
     *
     * @param entity 编辑会话实体
     * @return 编辑会话持久化对象
     */
    public static EditSessionPO toPO(EditSessionEntity entity) {
        EditSessionPO po = new EditSessionPO();
        po.setId(entity.getId());
        po.setBizType(entity.getBizType());
        po.setEditor(entity.getEditor());
        po.setEditorDisplayName(entity.getEditorDisplayName());
        po.setStatus(entity.getStatus().getCode());
        po.setStartTime(entity.getStartTime());
        po.setLastActiveTime(entity.getLastActiveTime());
        po.setExpireTime(entity.getExpireTime());
        po.setRemark(entity.getRemark());
        po.setCreatedTime(entity.getCreatedTime());
        po.setUpdatedTime(entity.getUpdatedTime());
        po.setVersion(entity.getVersion());

        return po;
    }

    /**
     * 编辑会话持久化对象转换为实体对象
     *
     * @param po 编辑会话持久化对象
     * @return 编辑会话实体对象
     */
    public static EditSessionEntity toEntity(EditSessionPO po) {
        return EditSessionEntity.builder()
                .id(po.getId())
                .bizType(po.getBizType())
                .editor(po.getEditor())
                .editorDisplayName(po.getEditorDisplayName())
                .status(EditSessionStatus.fromCode(po.getStatus()))
                .startTime(po.getStartTime())
                .lastActiveTime(po.getLastActiveTime())
                .expireTime(po.getExpireTime())
                .remark(po.getRemark())
                .createdTime(po.getCreatedTime())
                .updatedTime(po.getUpdatedTime())
                .version(po.getVersion())
                .build();
    }

    /**
     * 编辑会话实体列表转换为持久化对象列表
     *
     * @param entities 编辑会话实体列表
     * @return 编辑会话持久化对象列表
     */
    public static List<EditSessionPO> toPOList(List<EditSessionEntity> entities) {
        if (CollectionUtils.isEmpty(entities)) {
            return Collections.emptyList();
        }

        return entities.stream()
                .map(EditSessionConverter::toPO)
                .collect(Collectors.toList());
    }

    /**
     * 编辑会话持久化对象列表转换为实体对象列表
     *
     * @param poList 编辑会话持久化对象列表
     * @return 编辑会话实体对象列表
     */
    public static List<EditSessionEntity> toEntityList(List<EditSessionPO> poList) {
        if (CollectionUtils.isEmpty(poList)) {
            return Collections.emptyList();
        }

        return poList.stream()
                .map(EditSessionConverter::toEntity)
                .collect(Collectors.toList());
    }

}
