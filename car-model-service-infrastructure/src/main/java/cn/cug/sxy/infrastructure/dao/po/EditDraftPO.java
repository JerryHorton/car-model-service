package cn.cug.sxy.infrastructure.dao.po;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/16 15:42
 * @Description 编辑草稿持久化对象
 * @Author jerryhotton
 */

@Data
public class EditDraftPO {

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

}
