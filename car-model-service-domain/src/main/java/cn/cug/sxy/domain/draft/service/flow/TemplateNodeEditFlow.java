package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateNodeEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateNodeId;
import cn.cug.sxy.domain.structure.service.ITemplateService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/31
 * @Description 模板结构节点编辑流
 * @Author jerryhotton
 */

@Service("TEMPLATE_STRUCTURE_NODE")
public class TemplateNodeEditFlow extends AbstractEditFlowService {

    private final ITemplateService templateService;

    public TemplateNodeEditFlow(ITemplateService templateService) {
        this.templateService = templateService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return templateService.occupyAtomic(new TemplateNodeId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return templateService.clearEditor(new TemplateNodeId(bizKey), editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        StructureTemplateNodeEntity node = templateService.findNodeById(new TemplateNodeId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(node.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(node.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.TEMPLATE_STRUCTURE_NODE;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_TEMPLATE_STRUCTURE_NODE_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }
}

