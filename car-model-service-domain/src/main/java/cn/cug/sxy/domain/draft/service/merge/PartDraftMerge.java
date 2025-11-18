package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.part.model.entity.PartEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/29
 * @Description 备件草稿合并服务
 * @Author jerryhotton
 */

@Service
public class PartDraftMerge extends AbstractDraftMergeService<PartEntity> {

    @Override
    protected Long getBizKey(PartEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.PART;
    }

    @Override
    protected void setStatus(Status status, PartEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(PartEntity official, PartEntity update) {
        update.setCreator(official.getCreator());
        update.setId(official.getId());
    }

    @Override
    protected PartEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<PartEntity>() {
        }.getType());
    }

}

