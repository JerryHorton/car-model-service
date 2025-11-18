package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板草稿合并服务
 * @Author jerryhotton
 */

@Service
public class WorkHourFormatDraftMerge extends AbstractDraftMergeService<WorkHourFormatEntity> {

    @Override
    protected Long getBizKey(WorkHourFormatEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.WORK_HOUR_FORMAT;
    }

    @Override
    protected void setStatus(Status status, WorkHourFormatEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(WorkHourFormatEntity official, WorkHourFormatEntity update) {
        update.setCreator(official.getCreator());
        update.setId(update.getId());
    }

    @Override
    protected WorkHourFormatEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<WorkHourFormatEntity>() {
        }.getType());
    }

}

