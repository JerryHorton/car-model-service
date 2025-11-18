package cn.cug.sxy.domain.draft.adapter.repository;

import cn.cug.sxy.domain.draft.model.entity.EditSessionEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditLockInfo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/9/16 14:57
 * @Description 编辑会话仓储接口
 * @Author jerryhotton
 */

public interface IEditSessionRepository {

    /**
     * 保存编辑会话
     *
     * @param entity 编辑会话实体
     */
    void save(EditSessionEntity entity);

    /**
     * 更新编辑会话
     *
     * @param entity 编辑会话实体
     * @return 是否更新成功
     */
    boolean update(EditSessionEntity entity);

    /**
     * 根据ID查找编辑会话
     *
     * @param id 编辑会话ID
     * @return 编辑会话实体
     */
    Optional<EditSessionEntity> findById(Long id);

    /**
     * 根据业务类型和业务主键查找活动编辑会话
     *
     * @param bizType 业务类型
     * @param bizKey  业务主键
     * @return 编辑会话实体
     */
    Optional<EditSessionEntity> findActiveByBiz(String bizType, Long bizKey);

    /**
     * 根据当前时间查找过期的编辑会话
     *
     * @param now 当前时间
     * @return 过期的编辑会话列表
     */
    List<EditSessionEntity> findExpired(LocalDateTime now);

    /**
     * 重新激活编辑会话
     *
     * @param sessionId 会话ID
     * @return 是否成功
     */
    boolean reActivateSession(Long sessionId);

    /**
     * 查找用户最近一次活跃的编辑会话ID
     *
     * @param username 用户名
     * @return 最近一次活跃的编辑会话ID
     */
    Optional<Long> findLastActiveSessionId(String username);

    /**
     * 获取缓存的编辑会话锁
     *
     * @param cacheKey 缓存键
     * @return 编辑锁
     */
    EditLockInfo getCachedLock(String cacheKey);

    /**
     * 设置缓存的编辑会话锁
     *
     * @param cacheKey 缓存键
     * @param lockInfo 编辑锁信息
     */
    void setCachedLock(String cacheKey, EditLockInfo lockInfo);

    /**
     * 刷新缓存的编辑会话锁过期时间
     *
     * @param cacheKey 缓存键
     * @param lockInfo 编辑锁信息
     */
    void renewalCacheLock(String cacheKey, EditLockInfo lockInfo);

    /**
     * 移除缓存的编辑会话锁
     *
     * @param cacheKey 缓存键
     */
    void removeCachedLock(String cacheKey);

}
