package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.series.adapter.repository.ICarSeriesRepository;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.SeriesCode;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * @version 1.0
 * @Date 2025/7/21 15:35
 * @Description 车型系列命令服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class CarSeriesCommandService implements ICarSeriesCommandService {

    private final ICarSeriesRepository carSeriesRepository;
    private final ICarSeriesQueryService carSeriesQueryService;
    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    public CarSeriesCommandService(
            ICarSeriesRepository carSeriesRepository,
            ICarSeriesQueryService carSeriesQueryService,
            IEditDraftService editDraftService,
            ObjectMapper objectMapper) {
        this.carSeriesRepository = carSeriesRepository;
        this.carSeriesQueryService = carSeriesQueryService;
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    @Override
    public CarSeriesEntity createCarSeries(SeriesCode seriesCode, Brand brand, String seriesName, String description) {
        if (carSeriesRepository.existsByCode(seriesCode)) {
            throw new AppException(ResponseCode.CAR_SERIES_CODE_EXISTS_ERROR);
        }
        CarSeriesEntity carSeriesEntity = CarSeriesEntity.create(
                seriesCode,
                brand,
                seriesName,
                description
        );

        return carSeriesRepository.save(carSeriesEntity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CarSeriesEntity createCarSeriesDraft(
            SeriesCode seriesCode,
            Brand brand,
            String seriesName,
            String description,
            Long sessionId,
            String scopeId) {
        if (carSeriesRepository.existsByCode(seriesCode)) {
            throw new AppException(ResponseCode.CAR_SERIES_CODE_EXISTS_ERROR);
        }
        CarSeriesEntity carSeriesEntity = CarSeriesEntity.create(
                seriesCode,
                brand,
                seriesName,
                description
        );
        // 保存草稿
        try {
            String newContent = objectMapper.writeValueAsString(carSeriesEntity);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.CAR_SERIES.name(),
                    CurrentUserContext.username(),
                    EditType.CREATE.name(),
                    null,  // 新建时targetId为null
                    null,  // 新建时没有原始内容
                    newContent,
                    Status.ENABLED.name(),
                    "创建车系"
            );
            log.info("创建车系草稿成功 seriesCode={}", seriesCode.getCode());
        } catch (JsonProcessingException e) {
            log.error("创建车系草稿失败 seriesCode={}", seriesCode.getCode(), e);
            throw new AppException("创建车系草稿失败");
        }

        return carSeriesEntity;
    }

    @Override
    public boolean removeCarSeries(SeriesId seriesId) {
        return carSeriesRepository.remove(seriesId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCarSeries(SeriesId seriesId) {
        String username = CurrentUserContext.username();
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        // 获取车系实体
        CarSeriesEntity carSeriesEntity = carSeriesQueryService.getById(seriesId);
        if (carSeriesEntity == null) {
            throw new AppException("车系不存在");
        }
        try {
            String originContent = objectMapper.writeValueAsString(carSeriesEntity);
            // 保存删除草稿
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.CAR_SERIES.name(),
                    username,
                    EditType.DELETE.name(),
                    seriesId.getId(),
                    originContent,
                    null,
                    Status.ENABLED.name(),
                    "删除车系"
            );
            log.info("删除车系草稿成功 seriesId={}", seriesId.getId());

            return true;
        } catch (JsonProcessingException e) {
            log.error("删除车系草稿失败 seriesId={}", seriesId.getId(), e);
            throw new AppException("删除车系草稿失败");
        }
    }

    @Override
    public int updateCarSeries(CarSeriesEntity carSeriesEntity) {
        return carSeriesRepository.update(carSeriesEntity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CarSeriesEntity updateCarSeriesWithDraft(
            SeriesId seriesId,
            SeriesCode seriesCode,
            Brand brand,
            String seriesName,
            String description,
            Long sessionId,
            String scopeId) {
        String username = CurrentUserContext.username();
        // 获取原始车系实体
        CarSeriesEntity originalEntity = carSeriesQueryService.getById(seriesId);
        if (originalEntity == null) {
            throw new AppException("车系不存在");
        }
        CarSeriesEntity updated;
        try {
            String originContent = objectMapper.writeValueAsString(originalEntity);
            updated = originalEntity.update(seriesCode, brand, seriesName, description);
            String newContent = objectMapper.writeValueAsString(updated);
            // 保存更新草稿
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.CAR_SERIES.name(),
                    username,
                    EditType.UPDATE.name(),
                    seriesId.getId(),
                    originContent,
                    newContent,
                    Status.ENABLED.name(),
                    "更新车系"
            );
            log.info("更新车系草稿成功 seriesId={}", seriesId.getId());
        } catch (JsonProcessingException e) {
            log.error("更新车系草稿失败 seriesId={}", seriesId.getId(), e);
            throw new AppException("更新车系草稿失败");
        }

        return updated;
    }

    @Override
    public boolean occupyAtomic(SeriesId seriesId, String editor) {
        return carSeriesRepository.occupyAtomic(seriesId, editor);
    }

    @Override
    public int clearEditor(Long seriesId, String editor) {
        return carSeriesRepository.clearEditor(seriesId, editor);
    }

}
