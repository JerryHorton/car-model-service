package cn.cug.sxy.domain.draft.service;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.model.valobj.EditDraftPage;
import cn.cug.sxy.types.enums.BizType;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/9/16 15:55
 * @Description 编辑草稿服务接口
 * @Author jerryhotton
 */

public interface IEditDraftService {

    /**
     * 追加草稿
     *
     * @param sessionId     会话ID
     * @param scopeId       作用域ID
     * @param bizType       业务类型
     * @param operator      操作人
     * @param opType        操作类型
     * @param targetId      目标ID
     * @param originContent 原始内容
     * @param newContent    新内容
     * @param status        状态
     * @param remark        备注
     */
    void appendDraft(Long sessionId, String scopeId, String bizType, String operator,
                     String opType, Long targetId, String originContent, String newContent, String status, String remark);

    /**
     * 根据会话ID删除草稿
     *
     * @param sessionId 会话ID
     */
    void deleteBySession(Long sessionId);

    /**
     * 根据会话ID和目标ID查询草稿
     *
     * @param sessionId 会话ID
     * @param scopeId   作用域ID
     * @param targetId  目标ID
     * @param bizType   业务类型
     * @return 草稿实体
     */
    Optional<EditDraftEntity> findDraftByTargetId(Long sessionId, String scopeId, Long targetId, BizType bizType);

    /**
     * 查询当前会话的所有草稿
     *
     * @param scopeId   范围ID
     * @param sessionId 会话ID
     * @param opType    操作类型
     * @param pageNo    页码
     * @param pageSize  每页大小
     * @return 草稿分页结果
     */
    EditDraftPage queryCurrentDraft(String scopeId, Long sessionId, String opType, Integer pageNo, Integer pageSize);

    /**
     * 启用指定草稿ID的草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    boolean enableDraft(Long draftId);

    /**
     * 删除指定序列号的草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    boolean deleteDraft(Long draftId);

    /**
     * 禁用指定草稿ID的草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    boolean disableDraft(Long draftId);

}
