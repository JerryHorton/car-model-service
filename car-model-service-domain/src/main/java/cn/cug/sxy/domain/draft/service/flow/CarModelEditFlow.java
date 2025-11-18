package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.ModelId;
import cn.cug.sxy.domain.series.service.ICarModelCommandService;
import cn.cug.sxy.domain.series.service.ICarModelQueryService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车型编辑流
 * @Author jerryhotton
 */

@Service("CAR_MODEL")
public class CarModelEditFlow extends AbstractEditFlowService {

    private final ICarModelQueryService carModelQueryService;
    private final ICarModelCommandService carModelCommandService;

    public CarModelEditFlow(
            ICarModelQueryService carModelQueryService,
            ICarModelCommandService carModelCommandService) {
        this.carModelQueryService = carModelQueryService;
        this.carModelCommandService = carModelCommandService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return carModelCommandService.occupyAtomic(new ModelId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return carModelCommandService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        CarModelEntity carModelEntity = carModelQueryService.getById(new ModelId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(carModelEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(carModelEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CAR_MODEL;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_CAR_MODEL_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

