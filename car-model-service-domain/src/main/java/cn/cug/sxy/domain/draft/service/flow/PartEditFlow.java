package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.part.model.entity.PartEntity;
import cn.cug.sxy.domain.part.model.valobj.PartId;
import cn.cug.sxy.domain.part.service.IPartCommandService;
import cn.cug.sxy.domain.part.service.IPartQueryService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/29
 * @Description 备件编辑流
 * @Author jerryhotton
 */

@Service("PART")
public class PartEditFlow extends AbstractEditFlowService {

    private final IPartQueryService partQueryService;
    private final IPartCommandService partCommandService;

    public PartEditFlow(
            IPartQueryService partQueryService,
            IPartCommandService partCommandService) {
        this.partQueryService = partQueryService;
        this.partCommandService = partCommandService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return partCommandService.occupyAtomic(new PartId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return partCommandService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        PartEntity partEntity = partQueryService.getPartById(new PartId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(partEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(partEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.PART;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_PART_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

