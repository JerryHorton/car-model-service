package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.draft.adapter.repository.IEditSessionRepository;
import cn.cug.sxy.domain.draft.model.entity.EditSessionEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditLockInfo;
import cn.cug.sxy.infrastructure.dao.IEditSessionDao;
import cn.cug.sxy.infrastructure.dao.converter.EditSessionConverter;
import cn.cug.sxy.infrastructure.dao.po.EditSessionPO;
import cn.cug.sxy.infrastructure.redis.IRedisService;
import org.springframework.stereotype.Repository;
import org.springframework.util.CollectionUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

/**
 * @version 1.0
 * @Date 2025/9/16 15:08
 * @Description 编辑会话仓储实现类
 * @Author jerryhotton
 */

@Repository
public class EditSessionRepository implements IEditSessionRepository {

    private final IEditSessionDao editSessionDao;
    private final IRedisService redisService;

    public EditSessionRepository(IEditSessionDao editSessionDao, IRedisService redisService) {
        this.editSessionDao = editSessionDao;
        this.redisService = redisService;
    }

    @Override
    public void save(EditSessionEntity entity) {
        EditSessionPO po = EditSessionConverter.toPO(entity);
        editSessionDao.insert(po);
        entity.setId(po.getId());
    }

    @Override
    public boolean update(EditSessionEntity entity) {
        return editSessionDao.update(EditSessionConverter.toPO(entity)) > 0;
    }

    @Override
    public Optional<EditSessionEntity> findById(Long id) {
        EditSessionPO po = editSessionDao.selectById(id);
        return Optional.ofNullable(po).map(EditSessionConverter::toEntity);
    }

    @Override
    public Optional<EditSessionEntity> findActiveByBiz(String bizType, Long bizKey) {
        EditSessionPO po = editSessionDao.selectActiveByBiz(bizType, bizKey);
        return Optional.ofNullable(po).map(EditSessionConverter::toEntity);
    }

    @Override
    public List<EditSessionEntity> findExpired(LocalDateTime now) {
        List<EditSessionPO> editSessionPOS = editSessionDao.selectExpired(now);
        if (CollectionUtils.isEmpty(editSessionPOS)) {
            return Collections.emptyList();
        }

        return EditSessionConverter.toEntityList(editSessionPOS);
    }

    @Override
    public boolean reActivateSession(Long sessionId) {
        return editSessionDao.updateStatusActive(sessionId) > 0;
    }

    @Override
    public Optional<Long> findLastActiveSessionId(String username) {
        return Optional.ofNullable(editSessionDao.selectLastActiveSessionId(username));
    }

    @Override
    public EditLockInfo getCachedLock(String cacheKey) {
        return redisService.getValue(cacheKey);
    }

    @Override
    public void setCachedLock(String cacheKey, EditLockInfo lockInfo) {
        long expireTime = Duration.between(LocalDateTime.now(), lockInfo.getExpireTime()).toMillis();
        redisService.setValue(cacheKey, lockInfo, expireTime, TimeUnit.MILLISECONDS);
    }

    @Override
    public void renewalCacheLock(String cacheKey, EditLockInfo lockInfo) {
        setCachedLock(cacheKey, lockInfo);
    }

    @Override
    public void removeCachedLock(String cacheKey) {
        redisService.remove(cacheKey);
    }

}
