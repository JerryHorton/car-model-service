package cn.cug.sxy.domain.draft.service.flow;

import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;

/**
 * @version 1.0
 * @Date 2025/9/16 09:19
 * @Description 编辑流服务接口
 * @Author jerryhotton
 */

public interface IEditFlowService {

    /**
     * 尝试获取编辑预占锁
     *
     * @param sessionId 会话ID
     * @param bizType   业务类型
     * @param bizKey    业务键
     * @param ttl       过期时间(单位：分钟)
     * @return 预占结果
     */
    AcquireResult acquire(Long sessionId, String bizType, Long bizKey, long ttl);

    /**
     * 释放编辑预占锁
     *
     * @param bizKey  业务键
     * @return 是否成功
     */
    boolean release(Long bizKey);



    /**
     * 发送心跳包
     *
     * @param sessionId 会话ID
     * @param ttl       超时时间(单位：分钟)
     * @return 是否成功
     */
    boolean heartbeat(Long sessionId, long ttl);

    /**
     * 使会话过期
     *
     * @param sessionId 会话ID
     * @return 是否成功
     */
    boolean expire(Long sessionId);


    /**
     * 为当前会话分配一个会话
     *
     * @return 会话ID
     */
    Long allocateSession(String username);

}
