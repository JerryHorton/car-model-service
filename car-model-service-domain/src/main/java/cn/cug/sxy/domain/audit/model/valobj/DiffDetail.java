package cn.cug.sxy.domain.audit.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 差异详情基类
 * @Author jerryhotton
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class DiffDetail {

    /**
     * 变更类型：新增/取消/修改
     */
    private String changeType;

    /**
     * 业务数据ID
     */
    private Long id;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 修改人
     */
    private String modifier;

    /**
     * 修改时间
     */
    private LocalDateTime modifiedTime;

}

