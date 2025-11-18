package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.usage.model.entity.ConfigCategoryEntity;
import cn.cug.sxy.domain.usage.model.valobj.ConfigCategoryId;
import cn.cug.sxy.domain.usage.service.ConfigQueryService;
import cn.cug.sxy.domain.usage.service.IConfigManagementService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/27
 * @Description 配置类别编辑流
 * @Author jerryhotton
 */

@Service("CONFIG_CATEGORY")
public class ConfigCategoryEditFlow extends AbstractEditFlowService {

    private final ConfigQueryService configQueryService;
    private final IConfigManagementService configManagementService;

    public ConfigCategoryEditFlow(
            ConfigQueryService configQueryService,
            IConfigManagementService configManagementService) {
        this.configQueryService = configQueryService;
        this.configManagementService = configManagementService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return configManagementService.occupyAtomicCategory(new ConfigCategoryId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return configManagementService.clearCategoryEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        ConfigCategoryEntity categoryEntity = configQueryService.getCategoryById(new ConfigCategoryId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(categoryEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(categoryEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CONFIG_CATEGORY;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_CONFIG_CATEGORY_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

