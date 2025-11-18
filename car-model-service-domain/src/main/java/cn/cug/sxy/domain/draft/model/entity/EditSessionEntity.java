package cn.cug.sxy.domain.draft.model.entity;

import cn.cug.sxy.domain.draft.model.valobj.EditSessionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/16 10:22
 * @Description 编辑会话实体类
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EditSessionEntity {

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
     * 状态：ACTIVE / EXPIRED / ARCHIVED
     */
    private EditSessionStatus status;
    /**
     * 会话开始时间
     */
    private LocalDateTime startTime;
    /**
     * 会话最后活跃时间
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
