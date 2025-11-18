package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.system.model.entity.SystemCategoryEntity;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.domain.system.service.ISystemCategoryService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/28
 * @Description 系统大类编辑流
 * @Author jerryhotton
 */

@Service("SYSTEM_CATEGORY")
public class SystemCategoryEditFlow extends AbstractEditFlowService {

    private final ISystemCategoryService systemCategoryService;

    public SystemCategoryEditFlow(ISystemCategoryService systemCategoryService) {
        this.systemCategoryService = systemCategoryService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return systemCategoryService.occupyAtomic(new CategoryId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return systemCategoryService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        SystemCategoryEntity systemCategoryEntity = systemCategoryService.findById(new CategoryId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(systemCategoryEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(systemCategoryEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.SYSTEM_CATEGORY;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_SYSTEM_CATEGORY_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

