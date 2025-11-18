package cn.cug.sxy.domain.draft.service.merge;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车系草稿合并服务
 * @Author jerryhotton
 */

@Service
public class CarSeriesDraftMerge extends AbstractDraftMergeService<CarSeriesEntity> {

    @Override
    protected Long getBizKey(CarSeriesEntity target) {
        return target.getId().getId();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CAR_SERIES;
    }

    @Override
    protected void setStatus(Status status, CarSeriesEntity target) {
        // CarSeriesEntity没有status字段，留空
    }

    @Override
    protected void copyReadonlyForUpdate(CarSeriesEntity official, CarSeriesEntity update) {
        update.setId(official.getId());
    }

    @Override
    protected CarSeriesEntity toViewFromDraft(EditDraftEntity draft) {
        return JSON.parseObject(draft.getNewContent(), new TypeReference<CarSeriesEntity>() {
        }.getType());
    }

}

