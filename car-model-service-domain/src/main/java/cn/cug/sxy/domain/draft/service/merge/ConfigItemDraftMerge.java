package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.usage.model.entity.ConfigItemEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/27
 * @Description 配置项草稿合并服务
 * @Author jerryhotton
 */

@Service
public class ConfigItemDraftMerge extends AbstractDraftMergeService<ConfigItemEntity> {

    @Override
    protected Long getBizKey(ConfigItemEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CONFIG_ITEM;
    }

    @Override
    protected void setStatus(Status status, ConfigItemEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(ConfigItemEntity official, ConfigItemEntity update) {
        update.setId(official.getId());
        update.setCreator(official.getCreator());
        update.setCreatedTime(official.getCreatedTime());
    }

    @Override
    protected ConfigItemEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<ConfigItemEntity>() {
        }.getType());
    }

}

