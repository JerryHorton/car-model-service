package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateNodeEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * @version 1.0
 * @Date 2025/10/31
 * @Description 模板结构节点草稿合并服务
 * @Author jerryhotton
 */

@Service
public class TemplateNodeDraftMerge extends AbstractDraftMergeService<StructureTemplateNodeEntity> {

    @Override
    protected void addCreated(Map<Long, StructureTemplateNodeEntity> officialMap, EditDraftEntity draft) {
        StructureTemplateNodeEntity nodeEntity = toViewFromDraft(draft);
        officialMap.put(getBizKey(nodeEntity), nodeEntity);
    }

    @Override
    protected Long getBizKey(StructureTemplateNodeEntity target) {
        return target.getId() != null ? target.getId().getId() : null;
    }

    @Override
    protected BizType getBizType() {
        return BizType.TEMPLATE_STRUCTURE_NODE;
    }

    @Override
    protected void setStatus(Status status, StructureTemplateNodeEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(StructureTemplateNodeEntity official, StructureTemplateNodeEntity update) {
        update.setCreator(official.getCreator());
        update.setCreatedTime(official.getCreatedTime());
        update.setId(official.getId());
        update.setTemplateId(official.getTemplateId());
    }

    @Override
    protected StructureTemplateNodeEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<StructureTemplateNodeEntity>() {
        }.getType());
    }
}

