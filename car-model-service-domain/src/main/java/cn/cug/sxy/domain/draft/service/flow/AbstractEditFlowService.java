package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.adapter.port.IUserInfoQueryPort;
import cn.cug.sxy.domain.draft.adapter.repository.IEditSessionRepository;
import cn.cug.sxy.domain.draft.model.entity.EditSessionEntity;
import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.draft.model.valobj.EditLockInfo;
import cn.cug.sxy.domain.draft.service.IEditSessionService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.types.enums.BizType;
import jakarta.annotation.Resource;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * @version 1.0
 * @Date 2025/9/16 09:29
 * @Description 编辑流服务抽象类
 * @Author jerryhotton
 */

public abstract class AbstractEditFlowService implements IEditFlowService {

    @Resource
    protected IUserInfoQueryPort userInfoQueryPort;

    @Resource
    protected IEditSessionService editSessionService;

    @Resource
    protected IEditSessionRepository editSessionRepository;

    @Override
    public AcquireResult acquire(Long sessionId, String bizType, Long bizKey, long ttl) {
        String editor = CurrentUserContext.username();
        String displayName = CurrentUserContext.displayName();
        LocalDateTime expireTime = LocalDateTime.now().plusMinutes(ttl);
        String cacheKey = generateCacheKey(bizType, bizKey);
        // 尝试从缓存获取锁，快速判断
        EditLockInfo cachedLock = editSessionRepository.getCachedLock(cacheKey);
        // 缓存中存在锁且持有者不是当前编辑人
        if (cachedLock != null && !Objects.equals(cachedLock.getLockHolder(), editor)) {
            // 返回失败结果（当前占用者信息）
            return getFailResult(bizKey);
        }
        // 缓存中不存在锁
        if (cachedLock == null) {
            // 尝试占用原子锁
            boolean acquired = occupyAtomic(bizKey, editor);
            // 占用失败
            if (!acquired) {
                // 返回失败结果（当前占用者信息）
                return getFailResult(bizKey);
            }
            // 占用成功则缓存锁信息
            try {
                editSessionRepository.setCachedLock(cacheKey, EditLockInfo.builder()
                        .lockHolder(editor)
                        .expireTime(expireTime)
                        .build());
            } catch (Exception ignore) {
                // 缓存失败则忽略异常，数据库层面已经获取到锁
            }
        } else {
            // 缓存中存在锁且持有者是当前编辑人，刷新过期时间
            cachedLock.setLockHolder(editor);
            editSessionRepository.renewalCacheLock(cacheKey, cachedLock);
        }
        // 占用成功，若不存在编辑会话，则创建
        if (!editSessionService.isActive(sessionId)) {
            EditSessionEntity editSessionEntity = editSessionService.create(
                    getBizType().name(),
                    editor,
                    userInfoQueryPort.getDisplayName(editor),
                    expireTime);
            sessionId = editSessionEntity.getId();
        } else {
            // 刷新编辑会话过期时间
            heartbeat(sessionId, ttl);
        }

        return AcquireResult.builder()
                .success(true)
                .sessionId(sessionId)
                .lockHolder(editor)
                .lockedHolderDisplayName(displayName)
                .expireTime(expireTime)
                .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean release(Long bizKey) {
        // 释放原子锁
        boolean released = releaseAtomic(bizKey, CurrentUserContext.username());
        // 从缓存中移除锁
        String cacheKey = generateCacheKey(getBizType().name(), bizKey);
        editSessionRepository.removeCachedLock(cacheKey);

        return released;
    }

    @Override
    public boolean heartbeat(Long sessionId, long ttl) {
        LocalDateTime newExpireTime = LocalDateTime.now().plusMinutes(ttl);
        return editSessionService.refresh(sessionId, newExpireTime);
    }

    @Override
    public boolean expire(Long sessionId) {
        // 使会话过期
        return editSessionService.expire(sessionId);
    }

    @Override
    public Long allocateSession(String username) {
        EditSessionEntity editSessionEntity = editSessionService.create(getBizType().name(), username, userInfoQueryPort.getDisplayName(username), null);
        return editSessionEntity.getId();
    }

    /**
     * 尝试占用原子锁
     *
     * @param editor 编辑人
     * @return 是否成功
     */
    protected abstract boolean occupyAtomic(Long bizKey, String editor);

    /**
     * 释放原子锁
     *
     * @param editor 编辑人
     * @return 是否成功
     */
    protected abstract boolean releaseAtomic(Long bizKey, String editor);

    /**
     * 获取失败结果
     *
     * @param bizKey 业务键
     * @return 失败结果
     */
    protected abstract AcquireResult getFailResult(Long bizKey);

    /**
     * 获取业务类型
     *
     * @return 业务类型
     */
    protected abstract BizType getBizType();

    /**
     * 生成缓存键
     *
     * @param bizType 业务类型
     * @param bizKey  业务键
     * @return 缓存键
     */
    protected abstract String generateCacheKey(String bizType, Long bizKey);

}
