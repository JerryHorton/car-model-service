package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.series.adapter.repository.ICarModelRepository;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.ModelCode;
import cn.cug.sxy.domain.series.model.valobj.ModelId;
import cn.cug.sxy.domain.series.model.valobj.PowerType;
import cn.cug.sxy.domain.series.model.valobj.Brand;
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
import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/22 09:23
 * @Description 车型命令服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class CarModelCommandService implements ICarModelCommandService {

    private final ICarModelRepository carModelRepository;
    private final ICarModelQueryService carModelQueryService;
    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    public CarModelCommandService(
            ICarModelRepository carModelRepository,
            ICarModelQueryService carModelQueryService,
            IEditDraftService editDraftService,
            ObjectMapper objectMapper) {
        this.carModelRepository = carModelRepository;
        this.carModelQueryService = carModelQueryService;
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    @Override
    public CarModelEntity createCarModel(String bizId, ModelCode modelCode, Brand brand, PowerType powerType,
                                         SeriesId seriesId, String modelName, MultipartFile file, String description, String creator) {
        if (carModelRepository.existsByCode(modelCode)) {
            throw new IllegalArgumentException("车型编码已存在");
        }
        CarModelEntity carModelEntity = CarModelEntity.create(
                bizId,
                modelCode,
                brand,
                powerType,
                seriesId,
                modelName,
                null,
                description,
                creator
        );

        return carModelRepository.save(carModelEntity, file);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CarModelEntity createCarModelDraft(
            String bizId,
            ModelCode modelCode,
            Brand brand,
            PowerType powerType,
            SeriesId seriesId,
            String modelName,
            MultipartFile file,
            String description,
            Long sessionId,
            String scopeId) {
        if (carModelRepository.existsByCode(modelCode)) {
            throw new IllegalArgumentException("车型编码已存在");
        }
        CarModelEntity carModelEntity = CarModelEntity.create(
                bizId,
                modelCode,
                brand,
                powerType,
                seriesId,
                modelName,
                null,  // iconPath在文件上传后会设置
                description,
                CurrentUserContext.username()
        );
        // 保存草稿
        try {
            String newContent = objectMapper.writeValueAsString(carModelEntity);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.CAR_MODEL.name(),
                    CurrentUserContext.username(),
                    EditType.CREATE.name(),
                    null,  // 新建时targetId为null
                    null,  // 新建时没有原始内容
                    newContent,
                    Status.ENABLED.name(),
                    "创建车型"
            );
            if (file != null && !file.isEmpty()) {
                // 上传文件并获取路径
                carModelRepository.uploadModelIcon(carModelEntity, file);
            }
            log.info("创建车型草稿成功 modelCode={}", modelCode.getCode());
        } catch (JsonProcessingException e) {
            log.error("创建车型草稿失败 modelCode={}", modelCode.getCode(), e);
            throw new AppException("创建车型草稿失败");
        }

        return carModelEntity;
    }

    @Override
    public void uploadModelIcon(CarModelEntity carModelEntity, MultipartFile file) {
        carModelRepository.uploadModelIcon(carModelEntity, file);
    }

    @Override
    public boolean deleteModelIcon(String iconPath) {
        return carModelRepository.deleteModelIcon(iconPath);
    }

    @Override
    public int updateCarModel(CarModelEntity carModelEntity) {
        return carModelRepository.update(carModelEntity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CarModelEntity updateCarModelWithDraft(
            CarModelEntity carModelEntity,
            MultipartFile file,
            Long sessionId,
            String scopeId) {
        String username = CurrentUserContext.username();
        // 获取原始车型实体
        CarModelEntity originalEntity = carModelQueryService.getById(carModelEntity.getId());
        if (originalEntity == null) {
            throw new AppException("车型不存在");
        }
        try {
            String originContent = objectMapper.writeValueAsString(originalEntity);
            String newContent = objectMapper.writeValueAsString(carModelEntity);
            // 保存更新草稿
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.CAR_MODEL.name(),
                    username,
                    EditType.UPDATE.name(),
                    carModelEntity.getId().getId(),
                    originContent,
                    newContent,
                    Status.ENABLED.name(),
                    "更新车型"
            );
            // 更新草稿中的车型图标(如果有新文件上传)
            if (file != null && !file.isEmpty()) {
                carModelRepository.updateModelIconWithDraft(carModelEntity, file);
            }
            log.info("更新车型草稿成功 modelId={}", carModelEntity.getId().getId());
        } catch (JsonProcessingException e) {
            log.error("更新车型草稿失败 modelId={}", carModelEntity.getId().getId(), e);
            throw new AppException("更新车型草稿失败");
        }

        return carModelEntity;
    }

    @Override
    public CarModelEntity enableCarModel(ModelId modelId) {
        Optional<CarModelEntity> carModelEntityOpt = carModelRepository.findById(modelId);
        if (carModelEntityOpt.isEmpty()) {
            throw new AppException(ResponseCode.CAR_MODEL_NOT_EXIST_ERROR);
        }
        CarModelEntity carModelEntity = carModelEntityOpt.get();
        carModelEntity.enable();
        carModelRepository.update(carModelEntity);

        return carModelEntity;
    }

    @Override
    public CarModelEntity deprecateCarModel(ModelId modelId) {
        Optional<CarModelEntity> carModelEntityOpt = carModelRepository.findById(modelId);
        if (carModelEntityOpt.isEmpty()) {
            throw new AppException(ResponseCode.CAR_MODEL_NOT_EXIST_ERROR);
        }
        CarModelEntity carModelEntity = carModelEntityOpt.get();
        carModelEntity.disable();
        carModelRepository.update(carModelEntity);

        return carModelEntity;
    }

    @Override
    public boolean removeCarModel(ModelId modelId) {
        return carModelRepository.remove(modelId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCarModelWithDraft(ModelId modelId) {
        String username = CurrentUserContext.username();
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();

        // 获取车型实体
        CarModelEntity carModelEntity = carModelQueryService.getById(modelId);
        if (carModelEntity == null) {
            throw new AppException("车型不存在");
        }

        try {
            String originContent = objectMapper.writeValueAsString(carModelEntity);
            // 保存删除草稿
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.CAR_MODEL.name(),
                    username,
                    EditType.DELETE.name(),
                    modelId.getId(),
                    originContent,
                    null,
                    Status.ENABLED.name(),
                    "删除车型"
            );
            log.info("删除车型草稿成功 modelId={}", modelId.getId());
            return true;
        } catch (JsonProcessingException e) {
            log.error("删除车型草稿失败 modelId={}", modelId.getId(), e);
            throw new AppException("删除车型草稿失败");
        }
    }

    @Override
    public boolean occupyAtomic(ModelId modelId, String editor) {
        return carModelRepository.occupyAtomic(modelId, editor);
    }

    @Override
    public int clearEditor(Long modelId, String editor) {
        return carModelRepository.clearEditor(modelId, editor);
    }

}
