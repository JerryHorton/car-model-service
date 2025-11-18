package cn.cug.sxy.infrastructure.dao.po;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/16 15:09
 * @Description 编辑会话持久化对象
 * @Author jerryhotton
 */

@Data
public class EditSessionPO {

    /**
     * 主键ID
     */
    private Long id;
    /**
     * 业务类型
     */
    private String bizType;
    /**
     * 编辑人
     */
    private String editor;
    /**
     * 编辑人显示名称
     */
    private String editorDisplayName;
    /**
     * 状态
     */
    private String status;
    /**
     * 会话开始时间
     */
    private LocalDateTime startTime;
    /**
     * 最近活跃时间
     */
    private LocalDateTime lastActiveTime;
    /**
     * 会话过期时间
     */
    private LocalDateTime expireTime;
    /**
     * 备注
     */
    private String remark;
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
    /**
     * 版本号
     */
    private Long version;

}
