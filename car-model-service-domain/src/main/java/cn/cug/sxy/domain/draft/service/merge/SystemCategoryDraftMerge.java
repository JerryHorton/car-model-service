package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.system.model.entity.SystemCategoryEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/28
 * @Description 系统大类草稿合并服务
 * @Author jerryhotton
 */

@Service
public class SystemCategoryDraftMerge extends AbstractDraftMergeService<SystemCategoryEntity> {

    @Override
    protected Long getBizKey(SystemCategoryEntity target) {
        return target.getCategoryId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.SYSTEM_CATEGORY;
    }

    @Override
    protected void setStatus(Status status, SystemCategoryEntity target) {
        target.setStatus(Status.valueOf(status.name()));
    }

    @Override
    protected void copyReadonlyForUpdate(SystemCategoryEntity official, SystemCategoryEntity update) {
        update.setCategoryId(official.getCategoryId());
        update.setCreator(official.getCreator());
        update.setCreatedTime(official.getCreatedTime());
    }

    @Override
    protected SystemCategoryEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<SystemCategoryEntity>() {
        }.getType());
    }

}

