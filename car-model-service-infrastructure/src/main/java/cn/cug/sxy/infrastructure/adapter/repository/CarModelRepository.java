package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.series.adapter.repository.ICarModelRepository;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.*;
import cn.cug.sxy.infrastructure.dao.IEditDraftDao;
import cn.cug.sxy.infrastructure.dao.converter.CarModelConverter;
import cn.cug.sxy.infrastructure.dao.ICarModelDao;
import cn.cug.sxy.infrastructure.dao.po.CarModelPO;
import cn.cug.sxy.infrastructure.minio.AsyncFileUploader;
import cn.cug.sxy.infrastructure.minio.FileUploadUtil;
import cn.cug.sxy.infrastructure.minio.IMinIOService;
import cn.cug.sxy.infrastructure.redis.IRedisService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.Status;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @version 1.0
 * @Date 2025/7/21 19:21
 * @Description 车型仓储实现
 * @Author jerryhotton
 */

@Slf4j
@Repository
public class CarModelRepository extends AbstractRepository implements ICarModelRepository {

    private final ICarModelDao carModelDao;
    private final IEditDraftDao editDraftDao;
    private final IMinIOService minIOService;
    private final AsyncFileUploader asyncFileUploader;
    private final IRedisService redisService;
    private final ObjectMapper objectMapper;


    public CarModelRepository(
            ICarModelDao carModelDao,
            IEditDraftDao editDraftDao,
            IMinIOService fileStorageService,
            AsyncFileUploader asyncFileUploader,
            IRedisService redisService,
            ObjectMapper objectMapper) {
        this.carModelDao = carModelDao;
        this.editDraftDao = editDraftDao;
        this.minIOService = fileStorageService;
        this.asyncFileUploader = asyncFileUploader;
        this.redisService = redisService;
        this.objectMapper = objectMapper;
    }

    @Override
    public CarModelEntity save(CarModelEntity carModelEntity, MultipartFile file) {
        CarModelPO po = CarModelConverter.toPO(carModelEntity);
        // 插入车型基本信息
        carModelDao.insert(po);
        if (po.getId() != null && carModelEntity.getId() == null) {
            carModelEntity.setId(new ModelId(po.getId()));
        }
        // 异步上传车型图标
        uploadModelIcon(carModelEntity, file);

        return carModelEntity;
    }

    @Override
    public void uploadModelIcon(CarModelEntity carModelEntity, MultipartFile file) {
        // 异步上传车型图标
        try {
            asyncFileUploader.stageAndUploadAsync(
                    file,
                    carModelEntity.getBizId(),
                    (tempPath) -> {
                        String objectName = generateModelIconPath(carModelEntity.getId().getId(), file.getOriginalFilename());
                        minIOService.uploadFile(tempPath, objectName, file.getContentType());
                        carModelEntity.setIconPath(objectName);
                    },
                    () -> carModelDao.updateModelIconPath(carModelEntity.getId().getId(), carModelEntity.getIconPath()),
                    (e) -> log.info("上传车型图标失败, modelId: {}", carModelEntity.getId().getId(), e)
            );
        } catch (Exception ignored) {

        }
    }

    @Override
    public void updateModelIconWithDraft(CarModelEntity carModelEntity, MultipartFile file) {
        String scopeId = CurrentUserContext.scopeId();
        Long sessionId = CurrentUserContext.sessionId();
        // 异步上传车型图标
        try {
            asyncFileUploader.stageAndUploadAsync(
                    file,
                    carModelEntity.getBizId(),
                    (tempPath) -> {
                        String objectName = generateModelIconPath(carModelEntity.getId().getId(), file.getOriginalFilename());
                        minIOService.uploadFile(tempPath, objectName, file.getContentType());
                        carModelEntity.setIconPath(objectName);
                    },
                    () -> {
                        String newContent;
                        try {
                            newContent = objectMapper.writeValueAsString(carModelEntity);
                        } catch (JsonProcessingException e) {
                            throw new RuntimeException(e);
                        }
                        log.info("更新车型图标草稿成功, modelId: {}", carModelEntity.getId().getId());
                        editDraftDao.updateNewContent(carModelEntity.getId().getId(), scopeId, sessionId, newContent);
                    },
                    (e) -> log.info("更新车型图标失败, modelId: {}", carModelEntity.getId().getId(), e)
            );
        } catch (Exception ignored) {

        }
    }

    @Override
    public int update(CarModelEntity carModelEntity) {
        return carModelDao.update(CarModelConverter.toPO(carModelEntity));
    }

    @Override
    public Optional<CarModelEntity> findById(ModelId modelId) {
        if (modelId == null) {
            return Optional.empty();
        }
        String cacheKey = Constants.RedisKey.CAR_MODEL_BY_ID_KEY + modelId.getId();
        CarModelPO carModelPO = getDataFromCacheOrDB(cacheKey, () -> carModelDao.selectByModelId(modelId.getId()));
        if (carModelPO == null) {
            return Optional.empty();
        }

        return Optional.of(CarModelConverter.toEntity(carModelPO));
    }

    @Override
    public Optional<CarModelEntity> findByCode(ModelCode modelCode) {
        if (modelCode == null) {
            return Optional.empty();
        }
        String cacheKey = Constants.RedisKey.CAR_MODEL_BY_CODE_KEY + modelCode.getCode();
        CarModelPO carModelPO = getDataFromCacheOrDB(cacheKey, () -> carModelDao.selectByModelCode(modelCode.getCode()));
        if (carModelPO == null) {
            return Optional.empty();
        }

        return Optional.of(CarModelConverter.toEntity(carModelPO));
    }

    @Override
    public List<CarModelEntity> findByBrand(Brand brand) {
        if (brand == null) {
            return Collections.emptyList();
        }
        String cacheKey = Constants.RedisKey.CAR_MODEL_BY_BRAND_KEY + brand.getName();
        List<CarModelPO> carModelPOList = getDataFromCacheOrDB(cacheKey, () -> carModelDao.selectByBrand(brand.getName()));
        if (carModelPOList == null || carModelPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarModelConverter.toEntityList(carModelPOList);
    }

    @Override
    public List<CarModelEntity> findByPowerType(PowerType powerType) {
        if (powerType == null) {
            return Collections.emptyList();
        }
        String cacheKey = Constants.RedisKey.CAR_MODEL_BY_POWER_TYPE_KEY + powerType.getCode();
        List<CarModelPO> carModelPOList = getDataFromCacheOrDB(cacheKey, () -> carModelDao.selectByPowerType(powerType.getCode()));
        if (carModelPOList == null || carModelPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarModelConverter.toEntityList(carModelPOList);
    }

    @Override
    public List<CarModelEntity> findByStatus(Status status) {
        if (status == null) {
            return Collections.emptyList();
        }
        List<CarModelPO> carModelPOList = carModelDao.selectByStatus(status.getCode());
        if (carModelPOList == null || carModelPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarModelConverter.toEntityList(carModelPOList);
    }

    @Override
    public List<CarModelEntity> findBySeriesId(SeriesId seriesId) {
        if (seriesId == null) {
            return Collections.emptyList();
        }
        String cacheKey = Constants.RedisKey.CAR_MODEL_BY_SERIES_ID_KEY + seriesId.getId();
        List<CarModelPO> carModelPOList = getDataFromCacheOrDB(cacheKey, () -> carModelDao.selectBySeriesId(seriesId.getId()));
        if (carModelPOList == null || carModelPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarModelConverter.toEntityList(carModelPOList);
    }

    @Override
    public List<CarModelEntity> findByModelNameLike(String modelName) {
        if (modelName == null || modelName.isEmpty()) {
            return Collections.emptyList();
        }
        // 转义特殊字符，防止意外的通配符行为
        modelName = modelName.replace("%", "\\%").replace("_", "\\_");
        String modelNameLike = "%" + modelName + "%";
        List<CarModelPO> carModelPOList = carModelDao.selectByModelNameLike(modelNameLike);
        if (null == carModelPOList || carModelPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarModelConverter.toEntityList(carModelPOList);
    }

    @Override
    public CarModelPage queryPage(SeriesId seriesId, String code, String nameKeyword, String descriptionKeyword, String brand, String powerType, String status, int pageNo, int pageSize) {
        PageHelper.startPage(pageNo, pageSize);
        List<CarModelPO> carModelPOList = getDataFromCacheOrDB(
                Constants.RedisKey.CAR_MODEL_PAGE_BY_SERIES_ID_KEY + seriesId.getId() + Constants.UNDERLINE + pageNo + Constants.UNDERLINE + pageSize,
                () -> carModelDao.selectByCondition(seriesId.getId(), code, nameKeyword, descriptionKeyword, brand, powerType, status)
        );
        List<CarModelEntity> carModelEntityList = CarModelConverter.toEntityList(carModelPOList);
        PageInfo<CarModelEntity> pageInfo = new PageInfo<>(carModelEntityList);

        return CarModelPage.builder()
                .models(carModelEntityList)
                .total(pageInfo.getTotal())
                .totalPages(pageInfo.getPages())
                .currentPage(pageInfo.getPageNum())
                .build();
    }

    @Override
    public List<CarModelEntity> findAll() {
        List<CarModelPO> carModelPOList = carModelDao.selectAll();
        if (null == carModelPOList || carModelPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarModelConverter.toEntityList(carModelPOList);
    }

    @Override
    public boolean remove(ModelId modelId) {
        return carModelDao.deleteByModelId(modelId.getId()) == 1;
    }

    @Override
    public boolean deleteModelIcon(String iconPath) {
        return minIOService.deleteFile(iconPath);
    }

    @Override
    public boolean existsByCode(ModelCode modelCode) {
        return carModelDao.countByModelCode(modelCode.getCode()) > 0;
    }

    private String generateModelIconPath(Long modelId, String fileName) {
        // 生成路径格式: model-icons/brand_{brand}/model_{modelId}/yyyyMMdd/uuid_originalName
        String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String extension = FileUploadUtil.getFileExtension(fileName);
        String newFileName = uuid + extension;
        // 如果modelId为null，使用临时标识
        String modelPath = modelId != null ? "model_" + modelId : "temp_" + uuid.substring(0, 8);

        return String.format("model-icons/%s/%s/%s",
                modelPath, datePath, newFileName);
    }

    @Override
    public boolean occupyAtomic(ModelId modelId, String editor) {
        String lockKey = Constants.RedisKey.EDIT_CAR_MODEL_LOCK_KEY + modelId.getId();
        RLock lock = redisService.getLock(lockKey);
        try {
            // 尝试获取锁，超时时间为3秒
            boolean isLocked = lock.tryLock(3, 3, TimeUnit.SECONDS);
            if (isLocked) {
                CarModelEntity carModelEntity = findById(modelId).orElse(null);
                if (carModelEntity == null || ("EDITING".equals(carModelEntity.getEditStatus()) && !editor.equals(carModelEntity.getCurrentEditor()))) {
                    return false;
                }
                // 未被占用
                return editor.equals(carModelEntity.getCurrentEditor()) || updateCurrentEditor(modelId, editor) != 0;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }

        return false;
    }

    @Override
    public int clearEditor(Long modelId, String editor) {
        return carModelDao.removeEditor(modelId, editor);
    }

    private int updateCurrentEditor(ModelId modelId, String editor) {
        return carModelDao.updateCurrentEditor(modelId.getId(), editor);
    }

}
