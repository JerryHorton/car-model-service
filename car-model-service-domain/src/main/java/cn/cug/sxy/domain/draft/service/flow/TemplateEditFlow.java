package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;
import cn.cug.sxy.domain.structure.service.ITemplateService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/11/04
 * @Description 模板编辑流
 * @Author jerryhotton
 */

@Service("TEMPLATE_STRUCTURE")
public class TemplateEditFlow extends AbstractEditFlowService {

    private final ITemplateService templateService;

    public TemplateEditFlow(ITemplateService templateService) {
        this.templateService = templateService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return templateService.occupyAtomic(new TemplateId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return templateService.clearEditor(new TemplateId(bizKey), editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        StructureTemplateEntity template = templateService.findTemplateById(new TemplateId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(template.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(template.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.TEMPLATE_STRUCTURE;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_TEMPLATE_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

