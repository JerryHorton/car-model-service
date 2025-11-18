package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车型草稿合并服务
 * @Author jerryhotton
 */

@Service
public class CarModelDraftMerge extends AbstractDraftMergeService<CarModelEntity> {

    @Override
    protected Long getBizKey(CarModelEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CAR_MODEL;
    }

    @Override
    protected void setStatus(Status status, CarModelEntity target) {
        target.setStatus(status);
    }

    @Override
    protected void copyReadonlyForUpdate(CarModelEntity official, CarModelEntity update) {
        update.setId(official.getId());
    }

    @Override
    protected CarModelEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<CarModelEntity>() {
        }.getType());
    }

}

