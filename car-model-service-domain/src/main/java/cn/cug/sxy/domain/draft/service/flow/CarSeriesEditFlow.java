package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import cn.cug.sxy.domain.series.service.ICarSeriesCommandService;
import cn.cug.sxy.domain.series.service.ICarSeriesQueryService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.BizType;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车系编辑流
 * @Author jerryhotton
 */

@Service("CAR_SERIES")
public class CarSeriesEditFlow extends AbstractEditFlowService {

    private final ICarSeriesQueryService carSeriesQueryService;
    private final ICarSeriesCommandService carSeriesCommandService;

    public CarSeriesEditFlow(
            ICarSeriesQueryService carSeriesQueryService,
            ICarSeriesCommandService carSeriesCommandService) {
        this.carSeriesQueryService = carSeriesQueryService;
        this.carSeriesCommandService = carSeriesCommandService;
    }

    @Override
    protected boolean occupyAtomic(Long bizKey, String editor) {
        return carSeriesCommandService.occupyAtomic(new SeriesId(bizKey), editor);
    }

    @Override
    protected boolean releaseAtomic(Long bizKey, String editor) {
        return carSeriesCommandService.clearEditor(bizKey, editor) > 0;
    }

    @Override
    protected AcquireResult getFailResult(Long bizKey) {
        CarSeriesEntity carSeriesEntity = carSeriesQueryService.getById(new SeriesId(bizKey));

        return AcquireResult.builder()
                .success(false)
                .sessionId(null)
                .expireTime(null)
                .lockHolder(carSeriesEntity.getCurrentEditor())
                .lockedHolderDisplayName(userInfoQueryPort.getDisplayName(carSeriesEntity.getCurrentEditor()))
                .build();
    }

    @Override
    protected BizType getBizType() {
        return BizType.CAR_SERIES;
    }

    @Override
    protected String generateCacheKey(String bizType, Long bizKey) {
        return Constants.RedisKey.EDIT_CAR_SERIES_LOCK_KEY + bizType + Constants.UNDERLINE + bizKey;
    }

}

