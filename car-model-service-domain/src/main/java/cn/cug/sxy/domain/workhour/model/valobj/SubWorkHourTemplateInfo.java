package cn.cug.sxy.domain.workhour.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * @version 1.0
 * @Date 2025/01/XX
 * @Description 子工时模板信息值对象
 * @Author Auto
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubWorkHourTemplateInfo {
    /**
     * 工时代码
     */
    private String code;
    /**
     * 工时描述
     */
    private String description;
    /**
     * 标准工时（小时）
     */
    private BigDecimal standardHours;
    /**
     * 步骤顺序号
     */
    private Integer stepOrder;
}

