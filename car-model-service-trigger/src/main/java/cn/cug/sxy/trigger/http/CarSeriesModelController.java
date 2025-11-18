package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.ICarSeriesModelService;
import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;
import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.merge.CarModelDraftMerge;
import cn.cug.sxy.domain.draft.service.merge.CarSeriesDraftMerge;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.*;
import cn.cug.sxy.domain.series.service.ICarModelCommandService;
import cn.cug.sxy.domain.series.service.ICarModelQueryService;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.service.ICarSeriesCommandService;
import cn.cug.sxy.domain.series.service.ICarSeriesQueryService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.trigger.http.util.DraftQueryHelper;
import cn.cug.sxy.types.exception.AppException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/8/8 16:35
 * @Description 车型车系控制器
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/series/")
public class CarSeriesModelController implements ICarSeriesModelService {

    private final ICarSeriesQueryService carSeriesQueryService;
    private final ICarModelQueryService carModelQueryService;
    private final ICarSeriesCommandService carSeriesCommandService;
    private final ICarModelCommandService carModelCommandService;
    private final CarSeriesDraftMerge carSeriesDraftMerge;
    private final CarModelDraftMerge carModelDraftMerge;
    private final IEditDraftService editDraftService;
    private final ToVOConverter toVOConverter;

    public CarSeriesModelController(
            ICarSeriesQueryService carSeriesQueryService,
            ICarModelQueryService carModelQueryService,
            ICarSeriesCommandService carSeriesCommandService,
            ICarModelCommandService carModelCommandService,
            CarSeriesDraftMerge carSeriesDraftMerge,
            CarModelDraftMerge carModelDraftMerge,
            IEditDraftService editDraftService,
            ToVOConverter toVOConverter) {
        this.carSeriesQueryService = carSeriesQueryService;
        this.carModelQueryService = carModelQueryService;
        this.carSeriesCommandService = carSeriesCommandService;
        this.carModelCommandService = carModelCommandService;
        this.carSeriesDraftMerge = carSeriesDraftMerge;
        this.carModelDraftMerge = carModelDraftMerge;
        this.editDraftService = editDraftService;
        this.toVOConverter = toVOConverter;
    }

    @RequestMapping(value = "create_series", method = RequestMethod.POST)
    @Override
    public Response<CarSeriesVO> createSeries(@RequestBody @Valid CarSeriesCreateRequestDTO requestDTO) {
        String seriesCode = requestDTO.getSeriesCode();
        String seriesName = requestDTO.getSeriesName();
        String brand = requestDTO.getBrand();
        String creator = CurrentUserContext.username();
        log.info("创建车系 seriesCode={}, seriesName={}, brand={}, creator={}",
                seriesCode, seriesName, brand, creator);

        return ControllerHelper.execute(() -> {
            // 使用草稿方式创建
            CarSeriesEntity carSeries = carSeriesCommandService.createCarSeriesDraft(
                    new SeriesCode(seriesCode),
                    new Brand(brand),
                    seriesName,
                    requestDTO.getDescription(),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId());
            log.info("创建车系草稿成功 seriesCode={}, seriesName={}, brand={}, creator={}",
                    seriesCode, seriesName, brand, creator);

            return toVOConverter.convertToCarSeriesVO(carSeries);
        }, "创建车系 seriesCode=" + seriesCode);
    }

    @RequestMapping(value = "create_model", method = RequestMethod.POST, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Override
    public Response<CarModelVO> createModel(@ModelAttribute @Valid CarModelCreateRequestDTO requestDTO) {
        Long seriesId = requestDTO.getSeriesId();
        String modelCode = requestDTO.getModelCode();
        String modelName = requestDTO.getModelName();
        String powerType = requestDTO.getPowerType();
        String creator = CurrentUserContext.username();
        log.info("创建车型 seriesId={}, modelCode={}, modelName={}, powerType={}, creator={}",
                seriesId, modelCode, modelName, powerType, creator);

        return ControllerHelper.execute(() -> {
            CarSeriesEntity seriesEntity = carSeriesQueryService.getById(new SeriesId(seriesId));
            if (seriesEntity == null) {
                throw new AppException("指定的车系不存在");
            }
            // 使用草稿方式创建
            CarModelEntity carModel = carModelCommandService.createCarModelDraft(
                    requestDTO.getBizId(),
                    new ModelCode(modelCode),
                    new Brand(requestDTO.getBrand()),
                    PowerType.fromCode(powerType),
                    new SeriesId(seriesId),
                    modelName,
                    requestDTO.getIconFile(),
                    requestDTO.getDescription(),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            log.info("创建车型草稿成功 modelCode={}, modelName={}, powerType={}, creator={}",
                    modelCode, modelName, powerType, creator);

            return toVOConverter.convertToCarModelVO(carModel);
        }, "创建车型 modelCode=" + modelCode);
    }

    @RequestMapping(value = "update_series", method = RequestMethod.POST)
    @Override
    public Response<CarSeriesVO> updateSeries(@RequestBody @Valid CarSeriesUpdateRequestDTO requestDTO) {
        Long seriesId = requestDTO.getSeriesId();
        String seriesCode = requestDTO.getSeriesCode();
        String brand = requestDTO.getBrand();
        String seriesName = requestDTO.getSeriesName();
        String description = requestDTO.getDescription();
        log.info("更新车系 seriesId={}", seriesId);

        return ControllerHelper.execute(() -> {
            // 使用草稿方式更新
            CarSeriesEntity carSeriesEntity = carSeriesCommandService.updateCarSeriesWithDraft(
                    new SeriesId(seriesId),
                    new SeriesCode(seriesCode),
                    new Brand(brand),
                    seriesName,
                    description,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            CarSeriesVO carSeriesVO = toVOConverter.convertToCarSeriesVO(carSeriesEntity);
            log.info("更新车系草稿成功 seriesId={}", requestDTO.getSeriesId());

            return carSeriesVO;
        }, "更新车系 seriesId=" + requestDTO.getSeriesId());
    }

    @RequestMapping(value = "update_model", method = RequestMethod.POST)
    @Override
    public Response<CarModelVO> updateModel(@ModelAttribute @Valid CarModelUpdateRequestDTO requestDTO) {
        log.info("更新车型 modelId={}", requestDTO.getModelId());

        return ControllerHelper.execute(() -> {
            CarModelEntity carModelEntity = carModelQueryService.getById(new ModelId(requestDTO.getModelId()));
            if (carModelEntity == null) {
                throw new AppException("车型不存在");
            }
            carModelEntity.update(
                    requestDTO.getModelCode(),
                    requestDTO.getModelName(),
                    requestDTO.getPowerType(),
                    requestDTO.getStatus(),
                    requestDTO.getDescription()
                    , requestDTO.getBizId());
            // 使用草稿方式更新
            carModelCommandService.updateCarModelWithDraft(
                    carModelEntity,
                    requestDTO.getIconFile(),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId());
            CarModelVO carModelVO = toVOConverter.convertToCarModelVO(carModelEntity);
            log.info("更新车型草稿成功 modelId={}", requestDTO.getModelId());

            return carModelVO;
        }, "更新车型 modelId=" + requestDTO.getModelId());
    }

    @RequestMapping(value = "query_all_series", method = RequestMethod.GET)
    @Override
    public Response<List<CarSeriesVO>> queryAllSeries() {
        log.info("查询所有车系");

        return ControllerHelper.execute(() -> {
            List<CarSeriesEntity> seriesEntities = carSeriesQueryService.getAll();
            // 合并草稿
            List<CarSeriesEntity> mergedSeries = carSeriesDraftMerge.mergeList(seriesEntities);
            List<CarSeriesVO> seriesVOs = mergedSeries.stream()
                    .map(toVOConverter::convertToCarSeriesVO)
                    .collect(Collectors.toList());
            log.info("查询所有车系成功 resultSize={}", seriesVOs.size());

            return seriesVOs;
        }, "查询所有车系");
    }

    @RequestMapping(value = "query_series_page", method = RequestMethod.POST)
    @Override
    public Response<CarSeriesPageVO> querySeriesPage(@RequestBody CarSeriesQueryRequestDTO requestDTO) {
        int pageNo = requestDTO.getPageNo() != null ? requestDTO.getPageNo() : 1;
        int pageSize = requestDTO.getPageSize() != null ? requestDTO.getPageSize() : 10;
        String code = requestDTO.getCode();
        String band = requestDTO.getBrand();
        log.info("分页查询车系 pageNo={}, pageSize={}", pageNo, pageSize);

        return ControllerHelper.execute(() -> {
            CarSeriesPage carSeriesPage = carSeriesQueryService.queryPage(
                    code != null ? new SeriesCode(code) : null,
                    band != null ? new Brand(band) : null,
                    requestDTO.getNameKeyword(),
                    requestDTO.getDescriptionKeyword(),
                    pageNo,
                    pageSize);
            List<CarSeriesEntity> mergedSeries = carSeriesDraftMerge.mergeList(carSeriesPage.getSeries());

            List<CarSeriesVO> seriesVOs = mergedSeries.stream()
                    .map(toVOConverter::convertToCarSeriesVO)
                    .collect(Collectors.toList());

            log.info("分页查询车系成功 pageNo={}, pageSize={}, total={}", pageNo, pageSize, carSeriesPage.getTotal());
            return CarSeriesPageVO.builder()
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .total(carSeriesPage.getTotal())
                    .totalPages(carSeriesPage.getTotalPages())
                    .series(seriesVOs)
                    .build();
        }, "分页查询车系");
    }

    @RequestMapping(value = "model/query_all_models", method = RequestMethod.GET)
    @Override
    public Response<List<CarModelVO>> queryAllModels() {
        log.info("查询所有车型");

        return ControllerHelper.execute(() -> {
            List<CarModelEntity> modelEntities = carModelQueryService.getAll();
            // 合并草稿
            List<CarModelEntity> mergedModels = carModelDraftMerge.mergeList(modelEntities);
            List<CarModelVO> modelVOs = mergedModels.stream()
                    .map(toVOConverter::convertToCarModelVO)
                    .collect(Collectors.toList());
            log.info("查询所有车型成功 resultSize={}", modelVOs.size());

            return modelVOs;
        }, "查询所有车型");
    }

    @RequestMapping(value = "model/query_model_page", method = RequestMethod.POST)
    @Override
    public Response<CarModelPageVO> queryModelPage(@RequestBody @Valid CarModelQueryRequestDTO requestDTO) {
        int pageNo = requestDTO.getPageNo() != null ? requestDTO.getPageNo() : 1;
        int pageSize = requestDTO.getPageSize() != null ? requestDTO.getPageSize() : 10;
        log.info("分页查询车型 pageNo={}, pageSize={}, seriesId={}",
                pageNo, pageSize, requestDTO.getSeriesId());

        return ControllerHelper.execute(() -> {
            CarModelPage carModelPage = carModelQueryService.queryPage(
                    new SeriesId(requestDTO.getSeriesId()),
                    requestDTO.getCode(),
                    requestDTO.getNameKeyword(),
                    requestDTO.getDescriptionKeyword(),
                    requestDTO.getBrand(),
                    requestDTO.getPowerType(),
                    requestDTO.getStatus(),
                    pageNo,
                    pageSize);
            // 合并草稿
            List<CarModelEntity> mergedModels = carModelDraftMerge.mergeList(carModelPage.getModels());
            List<CarModelVO> modelVOs = mergedModels.stream()
                    .map(toVOConverter::convertToCarModelVO)
                    .collect(Collectors.toList());
            log.info("分页查询车型成功 pageNo={}, pageSize={}, total={}", pageNo, pageSize, carModelPage.getTotal());

            return CarModelPageVO.builder()
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .total(carModelPage.getTotal())
                    .totalPages(carModelPage.getTotalPages())
                    .models(modelVOs)
                    .build();
        }, "分页查询车型");
    }

    @RequestMapping(value = "model/query_models_by_series_id", method = RequestMethod.GET)
    @Override
    public Response<List<CarModelVO>> queryModelsBySeriesId(Long seriesId) {
        log.info("根据车系ID查询车型，seriesId: {}", seriesId);

        return ControllerHelper.execute(() -> {
            if (seriesId == null || seriesId <= 0) {
                throw new AppException("车系ID不能为空或小于等于0");
            }
            List<CarModelEntity> modelEntities = carModelQueryService.getBySeriesId(new SeriesId(seriesId));
            List<CarModelEntity> mergedModelEntities = carModelDraftMerge.mergeList(modelEntities);
            List<CarModelVO> modelVOs = mergedModelEntities.stream()
                    .map(toVOConverter::convertToCarModelVO)
                    .collect(Collectors.toList());
            log.info("根据车系ID查询车型成功 seriesId={}, resultSize={}", seriesId, modelVOs.size());

            return modelVOs;
        }, "根据车系ID查询车型 seriesId=" + seriesId);
    }

    @RequestMapping(value = "series/query_draft", method = RequestMethod.POST)
    @Override
    public Response<CarSeriesDraftPageVO> queryCarSeriesDraft(@RequestBody EditDraftQueryRequestDTO requestDTO) {
        return DraftQueryHelper.queryDraftWithCustomPageVO(
                requestDTO,
                editDraftService,
                toVOConverter::convertToCarSeriesDraftVO,
                (draftVOs, total, pageNo, pageSize, totalPages) ->
                        CarSeriesDraftPageVO.builder()
                                .carSeriesDrafts(draftVOs)
                                .total(total)
                                .pageNo(pageNo)
                                .pageSize(pageSize)
                                .totalPages(totalPages)
                                .build(),
                "工时模板"
        );
    }

    @RequestMapping(value = "model/query_draft", method = RequestMethod.POST)
    @Override
    public Response<CarModelDraftPageVO> queryCarModelDraft(@RequestBody EditDraftQueryRequestDTO requestDTO) {
        return DraftQueryHelper.queryDraftWithCustomPageVO(
                requestDTO,
                editDraftService,
                toVOConverter::convertToCarModeDraftVO,
                (draftVOs, total, pageNo, pageSize, totalPages) ->
                        CarModelDraftPageVO.builder()
                                .carModelDrafts(draftVOs)
                                .total(total)
                                .pageNo(pageNo)
                                .pageSize(pageSize)
                                .totalPages(totalPages)
                                .build(),
                "工时模板"
        );
    }

    @RequestMapping(value = "delete_series", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteSeries(@RequestParam Long seriesId) {
        log.info("删除车系 seriesId={}", seriesId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = carSeriesCommandService.deleteCarSeries(new SeriesId(seriesId));
            log.info("删除车系成功 seriesId={}", seriesId);
            return result;
        }, "删除车系 seriesId=" + seriesId, false);
    }

    @RequestMapping(value = "model/delete_model", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteModel(@RequestParam Long modelId) {
        log.info("删除车型 modelId={}", modelId);

        return ControllerHelper.executeWithFailureData(() -> {
            // 使用草稿方式删除
            boolean result = carModelCommandService.deleteCarModelWithDraft(new ModelId(modelId));
            log.info("删除车型草稿成功 modelId={}", modelId);
            return result;
        }, "删除车型 modelId=" + modelId, false);
    }

}
