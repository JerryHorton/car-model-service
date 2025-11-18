package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * @version 1.0
 * @Date 2025/01/XX
 * @Description 子工时模板DTO
 * @Author Auto
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubWorkHourTemplateDTO {
    /**
     * 工时代码
     */
    @NotBlank(message = "工时代码不能为空")
    private String code;
    
    /**
     * 工时描述
     */
    private String description;
    
    /**
     * 标准工时（小时）
     */
    @NotNull(message = "标准工时不能为空")
    @DecimalMin(value = "0", message = "标准工时不能小于0")
    private BigDecimal standardHours;
    
    /**
     * 步骤顺序号
     */
    @NotNull(message = "步骤顺序号不能为空")
    @Min(value = 1, message = "步骤顺序号必须大于0")
    private Integer stepOrder;
}

