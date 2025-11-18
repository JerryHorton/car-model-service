package cn.cug.sxy.api;

import cn.cug.sxy.api.dto.AcquireRequestDTO;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.AcquireResultVO;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/18 09:09
 * @Description 编辑锁服务接口
 * @Author jerryhotton
 */

public interface IEditDraftService {

    /**
     * 预占编辑锁
     *
     * @param requestDTO 预占请求参数
     * @return 预占结果
     */
    Response<AcquireResultVO> acquireEditLock(AcquireRequestDTO requestDTO);

    /**
     * 释放编辑预占锁
     *
     * @param bizKey 业务键
     * @param bizType 业务类型
     * @return 是否成功
     */
    Response<Boolean> releaseEditLock(Long bizKey, String bizType);

    /**
     * 为当前会话分配一个会话
     * @param bizType 业务类型
     * @return 会话ID
     */
    Response<Long> allocateSession(String bizType);

    /**
     * 启用指定草稿ID的草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    Response<Boolean> enableDraft(Long draftId);

    /**
     * 禁用指定草稿ID的草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    Response<Boolean> disableDraft(Long draftId);

    /**
     * 删除指定草稿ID的草稿
     *
     * @param draftId 草稿ID
     * @return 是否成功
     */
    Response<Boolean> deleteDraft(Long draftId);

    /**
     * 提交草稿
     *
     * @param draftIds 草稿ID列表
     * @return 是否成功
     */
    Response<Boolean> submitDraft(List<Long> draftIds);

}
