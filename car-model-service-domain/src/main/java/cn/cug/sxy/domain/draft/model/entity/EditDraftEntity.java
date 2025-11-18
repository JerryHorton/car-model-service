package cn.cug.sxy.domain.draft.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/16 15:55
 * @Description
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EditDraftEntity {

    /**
     * 主键ID
     */
    private Long id;
     /**
     * 作用域ID
     */
    private String scopeId;
    /**
     * 会话ID
     */
    private Long sessionId;
    /**
     * 业务类型
     */
    private String bizType;
    /**
     * 操作人
     */
    private String operator;
    /**
     * 操作类型
     */
    private String opType;
    /**
     * 目标ID
     */
    private Long targetId;
    /**
     * 草稿序号
     */
    private Integer seqNo;
    /**
     * 草稿内容
     */
    private String newContent;
    /**
     * 状态
     */
    private String status;
    /**
     * 备注
     */
    private String remark;
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新草稿内容
     *
     * @param newContent 新的草稿内容
     * @param opType     操作类型
     */
    public void update(String newContent, String opType, String status, String remark) {
        this.newContent = newContent;
        this.opType = opType;
        this.status = status;
        this.remark = remark;
    }

}
