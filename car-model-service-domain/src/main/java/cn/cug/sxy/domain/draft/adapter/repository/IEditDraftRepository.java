package cn.cug.sxy.domain.draft.adapter.repository;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditDraftPage;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/16 16:09
 * @Description 编辑草稿仓储接口
 * @Author jerryhotton
 */

public interface IEditDraftRepository {

    /**
     * 保存草稿
     *
     * @param draftEntity 草稿实体
     */
    void save(EditDraftEntity draftEntity);

    /**
     * 更新草稿
     *
     * @param draftEntity 草稿实体
     */
    void update(EditDraftEntity draftEntity);

    /**
     * 根据作用域ID和会话ID查询草稿列表
     *
     * @param scopeId   作用域ID
     * @param sessionId 会话ID
     * @param opType    操作类型
     * @param pageNo    页码
     * @param pageSize  每页大小
     * @return 草稿分页结果
     */
    EditDraftPage findByScopeAndSession(String scopeId, Long sessionId, String opType, Integer pageNo, Integer pageSize);

    /**
     * 根据用户名和业务类型查询有效的草稿列表
     *
     * @param bizType 业务类型
     * @return 草稿列表
     */
    List<EditDraftEntity> findDraftByUserAndBiz(String bizType);

    /**
     * 下一个草稿序号
     *
     * @param sessionId 会话ID
     * @return 下一个草稿序号
     */
    Integer nextSeqNo(Long sessionId);

    /**
     * 根据会话ID删除草稿
     *
     * @param sessionId 会话ID
     */
    void deleteBySession(Long sessionId);

    /**
     * 根据会话ID和业务类型和业务ID查询草稿
     *
     * @param sessionId 会话ID
     * @param scopeId   作用域ID
     * @param bizType   业务类型
     * @param targetId  目标ID
     * @return 草稿实体
     */
    EditDraftEntity findBySessionAndBiz(Long sessionId, String scopeId, String bizType, Long targetId);

    /**
     * 根据草稿ID删除草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    boolean deleteByDraftId(Long draftId);

    /**
     * 根据草稿ID启用草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    boolean enableByDraftId(Long draftId);

    /**
     * 根据草稿ID禁用草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    boolean disableByDraftId(Long draftId);

    /**
     * 根据草稿ID查询草稿
     *
     * @param draftId 草稿ID
     * @return 草稿实体
     */
    EditDraftEntity findById(Long draftId);

    /**
     * 根据草稿ID列表批量查询草稿（只查询可用状态的）
     *
     * @param draftIds 草稿ID列表
     * @return 草稿实体列表
     */
    List<EditDraftEntity> findByIds(List<Long> draftIds);

}
