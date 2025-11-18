package cn.cug.sxy.domain.draft.service;

import cn.cug.sxy.domain.draft.model.entity.EditSessionEntity;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/16 10:22
 * @Description 编辑会话服务接口
 * @Author jerryhotton
 */

public interface IEditSessionService {

    /**
     * 创建编辑会话
     *
     * @param bizType           业务类型
     * @param editor            编辑人
     * @param editorDisplayName 编辑人显示名
     * @param expireTime        过期时间
     * @return 编辑会话实体
     */
    EditSessionEntity create(String bizType, String editor, String editorDisplayName, LocalDateTime expireTime);

    /**
     * 查找活跃编辑会话
     *
     * @param bizType 业务类型
     * @param bizKey  业务键
     * @return 编辑会话实体
     */
    EditSessionEntity findActive(String bizType, Long bizKey);

    /**
     * 刷新编辑会话过期时间
     *
     * @param sessionId     会话ID
     * @param newExpireTime 新的过期时间
     * @return 是否成功
     */
    boolean refresh(Long sessionId, LocalDateTime newExpireTime);

    /**
     * 过期编辑会话
     *
     * @param sessionId 会话ID
     * @return 是否成功
     */
    boolean expire(Long sessionId);

    /**
     * 检查编辑会话是否活跃
     *
     * @param sessionId 会话ID
     * @return 是否活跃
     */
    boolean isActive(Long sessionId);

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
    Long findLastActiveSessionId(String username);

}
