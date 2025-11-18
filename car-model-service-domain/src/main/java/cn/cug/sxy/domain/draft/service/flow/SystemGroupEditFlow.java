package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.system.model.entity.SystemGroupEntity;
import cn.cug.sxy.domain.system.model.valobj.GroupId;
import cn.cug.sxy.domain.system.service.ISystemGroupService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/28
 * @Description 系统分组编辑流
 * @Author jerryhotton
 */

@Service("SYSTEM_GROUP")
public class SystemGroupEditFlow extends AbstractEditFlowService {

    private final ISystemGroupService systemGroupService;

    public SystemGroupEditFlow(ISystemGroupService systemGroupService) {
        this.systemGroupService = systemGroupService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return systemGroupService.occupyAtomic(new GroupId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return systemGroupService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        SystemGroupEntity systemGroupEntity = systemGroupService.findById(new GroupId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(systemGroupEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(systemGroupEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.SYSTEM_GROUP;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_SYSTEM_GROUP_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

