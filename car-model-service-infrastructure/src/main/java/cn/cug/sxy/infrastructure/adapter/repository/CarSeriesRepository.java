package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.series.adapter.repository.ICarSeriesRepository;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.*;
import cn.cug.sxy.infrastructure.dao.converter.CarSeriesConverter;
import cn.cug.sxy.infrastructure.dao.ICarSeriesDao;
import cn.cug.sxy.infrastructure.dao.po.CarSeriesPO;
import cn.cug.sxy.infrastructure.redis.IRedisService;
import cn.cug.sxy.types.common.Constants;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.redisson.api.RLock;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * @version 1.0
 * @Date 2025/7/21 15:33
 * @Description 车型系列仓储实现
 * @Author jerryhotton
 */

@Repository
public class CarSeriesRepository extends AbstractRepository implements ICarSeriesRepository {

    private final ICarSeriesDao carSeriesDao;
    private final IRedisService redisService;

    public CarSeriesRepository(ICarSeriesDao carSeriesDao, IRedisService redisService) {
        this.carSeriesDao = carSeriesDao;
        this.redisService = redisService;
    }

    @Override
    public CarSeriesEntity save(CarSeriesEntity carSeriesEntity) {
        CarSeriesPO carSeriesPO = CarSeriesConverter.toPO(carSeriesEntity);
        carSeriesDao.insert(carSeriesPO);
        if (carSeriesPO.getId() != null && carSeriesEntity.getId() == null) {
            carSeriesEntity.setId(new SeriesId(carSeriesPO.getId()));
        }

        return carSeriesEntity;
    }

    @Override
    public boolean remove(SeriesId seriesId) {
        if (seriesId == null) {
            return false;
        }
        int count = carSeriesDao.deleteBySeriesId(seriesId.getId());

        return count == 1;
    }

    @Override
    public Optional<CarSeriesEntity> findById(SeriesId seriesId) {
        if (seriesId == null) {
            return Optional.empty();
        }
        String cacheKey = Constants.RedisKey.CAR_SERIES_BY_ID_KEY + seriesId.getId();
        CarSeriesPO carSeriesPO = getDataFromCacheOrDB(cacheKey, () -> carSeriesDao.selectById(seriesId.getId()));
        if (carSeriesPO == null) {
            return Optional.empty();
        }

        return Optional.of(CarSeriesConverter.toEntity(carSeriesPO));
    }

    @Override
    public Optional<CarSeriesEntity> findByCode(SeriesCode seriesCode) {
        if (seriesCode == null) {
            return Optional.empty();
        }
        String cacheKey = Constants.RedisKey.CAR_SERIES_BY_CODE_KEY + seriesCode.getCode();
        CarSeriesPO carSeriesPO = getDataFromCacheOrDB(cacheKey, () -> carSeriesDao.selectBySeriesCode(seriesCode.getCode()));
        if (null == carSeriesPO) {
            return Optional.empty();
        }

        return Optional.of(CarSeriesConverter.toEntity(carSeriesPO));
    }

    @Override
    public List<CarSeriesEntity> findSeriesByBrand(Brand brand) {
        if (brand == null) {
            return Collections.emptyList();
        }
        String cacheKey = Constants.RedisKey.CAR_SERIES_BY_BRAND_KEY + brand.getName();
        List<CarSeriesPO> carSeriesPOList = getDataFromCacheOrDB(cacheKey, () -> carSeriesDao.selectBySeriesBrand(brand.getName()));
        if (carSeriesPOList == null || carSeriesPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarSeriesConverter.toEntityList(carSeriesPOList);
    }

    @Override
    public List<CarSeriesEntity> findBySeriesNameLike(String seriesName) {
        if (null == seriesName || seriesName.isEmpty()) {
            return Collections.emptyList();
        }
        // 转义特殊字符，防止意外的通配符行为
        seriesName = seriesName.replace("%", "\\%").replace("_", "\\_");
        String seriesNameLike = "%" + seriesName + "%";
        List<CarSeriesPO> carSeriesPOList = carSeriesDao.selectBySeriesNameLike(seriesNameLike);
        if (null == carSeriesPOList || carSeriesPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarSeriesConverter.toEntityList(carSeriesPOList);
    }

    @Override
    public List<CarSeriesEntity> findAll() {
        List<CarSeriesPO> carSeriesPOList = carSeriesDao.selectAll();
        if (null == carSeriesPOList || carSeriesPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return CarSeriesConverter.toEntityList(carSeriesPOList);
    }

    @Override
    public boolean existsByCode(SeriesCode seriesCode) {
        CarSeriesPO carSeriesPO = carSeriesDao.selectBySeriesCode(seriesCode.getCode());

        return carSeriesPO != null;
    }

    @Override
    public int update(CarSeriesEntity carSeriesEntity) {
        CarSeriesPO carSeriesPO = CarSeriesConverter.toPO(carSeriesEntity);
        return carSeriesDao.update(carSeriesPO);
    }

    @Override
    public CarSeriesPage queryPage(SeriesCode code, Brand brand, String seriesName, String description, Integer pageNo, Integer pageSize) {
        PageHelper.startPage(pageNo, pageSize);
        List<CarSeriesPO> carSeriesPOList = getDataFromCacheOrDB(
                Constants.RedisKey.CAR_SERIES_PAGE_KEY + pageNo + pageSize,
                () -> carSeriesDao.selectByCondition(code == null ? null : code.getCode(), brand == null ? null : brand.getName(), seriesName, description)
        );
        List<CarSeriesEntity> seriesEntityList = CarSeriesConverter.toEntityList(carSeriesPOList);
        PageInfo<CarSeriesEntity> pageInfo = new PageInfo<>(seriesEntityList);

        return CarSeriesPage.builder()
                .series(seriesEntityList)
                .total(pageInfo.getTotal())
                .totalPages(pageInfo.getPages())
                .currentPage(pageNo)
                .build();
    }

    @Override
    public boolean occupyAtomic(SeriesId seriesId, String editor) {
        String lockKey = Constants.RedisKey.EDIT_CAR_SERIES_LOCK_KEY + seriesId.getId();
        RLock lock = redisService.getLock(lockKey);
        try {
            // 尝试获取锁，超时时间为3秒
            boolean isLocked = lock.tryLock(3, 3, TimeUnit.SECONDS);
            if (isLocked) {
                CarSeriesEntity carSeriesEntity = findById(seriesId).orElse(null);
                if (carSeriesEntity == null || ("EDITING".equals(carSeriesEntity.getEditStatus()) && !editor.equals(carSeriesEntity.getCurrentEditor()))) {
                    return false;
                }
                // 未被占用
                return editor.equals(carSeriesEntity.getCurrentEditor()) || updateCurrentEditor(seriesId, editor) != 0;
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
    public int clearEditor(Long seriesId, String editor) {
        return carSeriesDao.removeEditor(seriesId, editor);
    }

    private int updateCurrentEditor(SeriesId seriesId, String editor) {
        return carSeriesDao.updateCurrentEditor(seriesId.getId(), editor);
    }

}
