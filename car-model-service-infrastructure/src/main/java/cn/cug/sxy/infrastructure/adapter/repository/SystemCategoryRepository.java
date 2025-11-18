package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.system.adapter.repository.ISystemCategoryRepository;
import cn.cug.sxy.domain.system.model.entity.SystemCategoryEntity;
import cn.cug.sxy.domain.system.model.valobj.CategoryCode;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.infrastructure.dao.converter.SystemCategoryConverter;
import cn.cug.sxy.infrastructure.dao.ISystemCategoryDao;
import cn.cug.sxy.infrastructure.dao.po.SystemCategoryPO;
import cn.cug.sxy.infrastructure.redis.IRedisService;
import cn.cug.sxy.types.common.Constants;
import org.redisson.api.RLock;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * @version 1.0
 * @Date 2025/7/28 08:59
 * @Description
 * @Author jerryhotton
 */

@Repository
public class SystemCategoryRepository extends AbstractRepository implements ISystemCategoryRepository {

    private final ISystemCategoryDao systemCategoryDao;
    private final IRedisService redisService;

    public SystemCategoryRepository(
            ISystemCategoryDao systemCategoryDao,
            IRedisService redisService) {
        this.systemCategoryDao = systemCategoryDao;
        this.redisService = redisService;
    }

    @Override
    public void save(SystemCategoryEntity systemCategoryEntity) {
        SystemCategoryPO categoryPO = SystemCategoryConverter.toPO(systemCategoryEntity);
        systemCategoryDao.insert(categoryPO);
        systemCategoryEntity.setCategoryId(new CategoryId(categoryPO.getId()));
        String cacheKey = Constants.RedisKey.SYS_CATEGORY_BY_ID_KEY + categoryPO.getId();
        redisService.setValue(cacheKey, categoryPO);
        redisService.remove(Constants.RedisKey.SYS_CATEGORY_ALL_KEY);
    }

    @Override
    public int update(SystemCategoryEntity systemCategoryEntity) {
        SystemCategoryPO categoryPO = SystemCategoryConverter.toPO(systemCategoryEntity);
        int update = systemCategoryDao.update(categoryPO);
        String cacheKey = Constants.RedisKey.SYS_CATEGORY_BY_ID_KEY + categoryPO.getId();
        redisService.remove(cacheKey);

        return update;
    }

    @Override
    public Optional<SystemCategoryEntity> findById(CategoryId categoryId) {
        if (categoryId == null) {
            return Optional.empty();
        }
        String cacheKey = Constants.RedisKey.SYS_CATEGORY_BY_ID_KEY + categoryId.getId();
        SystemCategoryPO systemCategoryPO = getDataFromCacheOrDB(cacheKey, () -> systemCategoryDao.selectById(categoryId.getId()));
        if (systemCategoryPO == null) {
            return Optional.empty();
        }

        return Optional.of(SystemCategoryConverter.toEntity(systemCategoryPO));
    }

    @Override
    public Optional<SystemCategoryEntity> findByCategoryCode(CategoryCode categoryCode) {
        if (categoryCode == null) {
            return Optional.empty();
        }
        String cacheKey = Constants.RedisKey.SYS_CATEGORY_BY_CODE_KEY + categoryCode.getCode();
        SystemCategoryPO systemCategoryPO = getDataFromCacheOrDB(cacheKey, () -> systemCategoryDao.selectByCategoryCode(categoryCode.getCode()));
        if (systemCategoryPO == null) {
            return Optional.empty();
        }

        return Optional.of(SystemCategoryConverter.toEntity(systemCategoryPO));
    }

    @Override
    public List<SystemCategoryEntity> findAll() {
        String cacheKey = Constants.RedisKey.SYS_CATEGORY_ALL_KEY;
        List<SystemCategoryPO> systemCategoryPOList = getDataFromCacheOrDB(cacheKey, systemCategoryDao::selectAll);
        if (systemCategoryPOList == null || systemCategoryPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return SystemCategoryConverter.toEntityList(systemCategoryPOList);
    }

    @Override
    public List<SystemCategoryEntity> findByStatus(String status) {
        if (status == null) {
            return Collections.emptyList();
        }
        List<SystemCategoryPO> systemCategoryPOList = systemCategoryDao.selectByStatus(status);
        if (systemCategoryPOList == null || systemCategoryPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return SystemCategoryConverter.toEntityList(systemCategoryPOList);
    }

    @Override
    public List<SystemCategoryEntity> findByCategoryNameLike(String categoryName) {
        if (categoryName == null || categoryName.isEmpty()) {
            return Collections.emptyList();
        }
        // 转义特殊字符，防止意外的通配符行为
        categoryName = categoryName.replace("%", "\\%").replace("_", "\\_");
        String categoryNameLike = "%" + categoryName + "%";

        List<SystemCategoryPO> systemCategoryPOList = systemCategoryDao.selectByCategoryNameLike(categoryNameLike);
        if (systemCategoryPOList == null || systemCategoryPOList.isEmpty()) {
            return Collections.emptyList();
        }

        return SystemCategoryConverter.toEntityList(systemCategoryPOList);
    }

    @Override
    public boolean existsByCategoryCode(CategoryCode categoryCode) {
        if (categoryCode == null) {
            return false;
        }
        return systemCategoryDao.countByCategoryCode(categoryCode.getCode()) > 0;
    }

    @Override
    public int deleteById(CategoryId categoryId) {
        if (categoryId == null) {
            return 0;
        }
        int deleted = systemCategoryDao.deleteById(categoryId.getId());
        // 删除缓存
        String cacheKey = Constants.RedisKey.SYS_GROUP_BY_CATEGORY_ID_KEY + categoryId.getId();
        // 清除所有类别缓存，因为列表已变更
        redisService.remove(cacheKey);
        redisService.remove(Constants.RedisKey.SYS_CATEGORY_ALL_KEY);
        // 执行删除
        return deleted;
    }

    @Override
    public int logicalDeleteById(CategoryId categoryId) {
        if (categoryId == null) {
            return 0;
        }
        // 删除缓存
        String cacheKey = Constants.RedisKey.SYS_GROUP_BY_CATEGORY_ID_KEY + categoryId.getId();
        redisService.remove(cacheKey);
        // 清除所有类别缓存，因为列表已变更
        redisService.remove(Constants.RedisKey.SYS_CATEGORY_ALL_KEY);
        // 执行逻辑删除
        return systemCategoryDao.logicalDeleteById(categoryId.getId());
    }

    @Override
    public boolean occupyAtomic(CategoryId categoryId, String editor) {
        String lockKey = Constants.RedisKey.EDIT_SYSTEM_CATEGORY_LOCK_KEY + categoryId.getId();
        RLock lock = redisService.getLock(lockKey);
        try {
            // 尝试获取锁，超时时间为3秒
            boolean isLocked = lock.tryLock(3, 3, TimeUnit.SECONDS);
            if (isLocked) {
                SystemCategoryEntity categoryEntity = findById(categoryId).orElse(null);
                if (categoryEntity == null || (categoryEntity.getCurrentEditor() != null && !editor.equals(categoryEntity.getCurrentEditor()))) {
                    return false;
                }
                // 未被占用或已被当前编辑人占用
                return editor.equals(categoryEntity.getCurrentEditor()) || updateCurrentEditor(categoryId, editor) != 0;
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
    public int clearEditor(Long categoryId, String editor) {
        return systemCategoryDao.removeEditor(categoryId, editor);
    }

    private int updateCurrentEditor(CategoryId categoryId, String editor) {
        return systemCategoryDao.updateCurrentEditor(categoryId.getId(), editor);
    }

}
