package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.service.IWorkHourFormatQueryService;
import cn.cug.sxy.domain.workhour.service.WorkHourFormatCommandService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板编辑流
 * @Author jerryhotton
 */

@Service("WORK_HOUR_FORMAT")
public class WorkHourFormatEditFlow extends AbstractEditFlowService {

    private final IWorkHourFormatQueryService workHourFormatQueryService;
    private final WorkHourFormatCommandService workHourFormatCommandService;

    public WorkHourFormatEditFlow(
            IWorkHourFormatQueryService workHourFormatQueryService,
            WorkHourFormatCommandService workHourFormatCommandService) {
        this.workHourFormatQueryService = workHourFormatQueryService;
        this.workHourFormatCommandService = workHourFormatCommandService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return workHourFormatCommandService.occupyAtomic(new WorkHourFormatId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return workHourFormatCommandService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        WorkHourFormatEntity workHourFormatEntity = workHourFormatQueryService.queryById(new WorkHourFormatId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(workHourFormatEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(workHourFormatEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.WORK_HOUR_FORMAT;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_WORK_HOUR_FORMAT_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

