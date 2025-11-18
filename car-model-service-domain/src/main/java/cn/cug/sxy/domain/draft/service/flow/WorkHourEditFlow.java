package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourId;
import cn.cug.sxy.domain.workhour.service.IWorkHourQueryService;
import cn.cug.sxy.domain.workhour.service.WorkHourCommandService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/9/16 13:59
 * @Description 工时编辑流
 * @Author jerryhotton
 */

@Service("WORK_HOUR")
public class WorkHourEditFlow extends AbstractEditFlowService {

    private final IWorkHourQueryService workHourQueryService;
    private final WorkHourCommandService workHourCommandService;

    public WorkHourEditFlow(
            IWorkHourQueryService workHourQueryService,
            WorkHourCommandService workHourCommandService) {
        this.workHourQueryService = workHourQueryService;
        this.workHourCommandService = workHourCommandService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return workHourCommandService.occupyAtomic(new WorkHourId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return workHourCommandService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        WorkHourEntity workHourEntity = workHourQueryService.getById(new WorkHourId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(workHourEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(workHourEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.WORK_HOUR;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_WORK_HOUR_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}
