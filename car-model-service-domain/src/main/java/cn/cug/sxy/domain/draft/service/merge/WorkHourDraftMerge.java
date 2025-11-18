package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/9/17 14:09
 * @Description 工时草稿合并服务
 * @Author jerryhotton
 */

@Service
public class WorkHourDraftMerge extends AbstractDraftMergeService<WorkHourEntity> {

    @Override
    protected Long getBizKey(WorkHourEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.WORK_HOUR;
    }

    @Override
    protected void setStatus(Status status, WorkHourEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(WorkHourEntity official, WorkHourEntity update) {
        update.setCreator(official.getCreator());
        update.setId(update.getId());
    }

    @Override
    protected WorkHourEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<WorkHourEntity>() {
        }.getType());
    }

}
