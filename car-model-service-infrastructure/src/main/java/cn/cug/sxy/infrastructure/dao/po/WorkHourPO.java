package cn.cug.sxy.infrastructure.dao.po;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourPO extends BasePO {

    /**
     * 父ID（主工时）
     */
    private Long parentId;
    /**
     * 工时代码
     */
    private String code;
    /**
     * 备件ID
     */
    private Long partId;
    /**
     * 用法ID
     */
    private Long usageId;
    /**
     * 工时描述
     */
    private String description;
    /**
     * 标准工时（小时）
     */
    private BigDecimal standardHours;
    /**
     * 工时类型
     */
    private String type;
    /**
     * 步骤顺序号（主工时可为NULL，子工时需填写）
     */
    private Integer stepOrder;

}
