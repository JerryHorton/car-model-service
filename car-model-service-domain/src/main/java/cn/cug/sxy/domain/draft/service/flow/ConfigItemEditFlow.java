package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.usage.model.entity.ConfigItemEntity;
import cn.cug.sxy.domain.usage.model.valobj.ConfigItemId;
import cn.cug.sxy.domain.usage.service.ConfigQueryService;
import cn.cug.sxy.domain.usage.service.IConfigManagementService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/27
 * @Description 配置项编辑流
 * @Author jerryhotton
 */

@Service("CONFIG_ITEM")
public class ConfigItemEditFlow extends AbstractEditFlowService {

    private final ConfigQueryService configQueryService;
    private final IConfigManagementService configManagementService;

    public ConfigItemEditFlow(
            ConfigQueryService configQueryService,
            IConfigManagementService configManagementService) {
        this.configQueryService = configQueryService;
        this.configManagementService = configManagementService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return configManagementService.occupyAtomicItem(new ConfigItemId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return configManagementService.clearItemEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        ConfigItemEntity itemEntity = configQueryService.getItemById(new ConfigItemId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(itemEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(itemEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CONFIG_ITEM;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_CONFIG_ITEM_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

