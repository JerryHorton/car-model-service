package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/11/04
 * @Description 模板草稿合并服务
 * @Author jerryhotton
 */

@Service
public class TemplateDraftMerge extends AbstractDraftMergeService<StructureTemplateEntity> {

    @Override
    protected Long getBizKey(StructureTemplateEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.TEMPLATE_STRUCTURE;
    }

    @Override
    protected void setStatus(Status status, StructureTemplateEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(StructureTemplateEntity official, StructureTemplateEntity update) {
        update.setCreator(official.getCreator());
        update.setId(official.getId());
        update.setCreatedTime(official.getCreatedTime());
    }

    @Override
    protected StructureTemplateEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<StructureTemplateEntity>() {
        }.getType());
    }

}

