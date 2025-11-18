package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.system.model.entity.SystemGroupEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/28
 * @Description 系统分组草稿合并服务
 * @Author jerryhotton
 */

@Service
public class SystemGroupDraftMerge extends AbstractDraftMergeService<SystemGroupEntity> {

    @Override
    protected Long getBizKey(SystemGroupEntity target) {
        return target.getGroupId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.SYSTEM_GROUP;
    }

    @Override
    protected void setStatus(Status status, SystemGroupEntity target) {
        target.setStatus(Status.valueOf(status.name()));
    }

    @Override
    protected void copyReadonlyForUpdate(SystemGroupEntity official, SystemGroupEntity update) {
        update.setGroupId(official.getGroupId());
        update.setCreator(official.getCreator());
        update.setCreatedTime(official.getCreatedTime());
    }

    @Override
    protected SystemGroupEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<SystemGroupEntity>() {
        }.getType());
    }

}

