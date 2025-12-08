package cn.cug.sxy.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/01/XX
 * @Description 从模板创建工时树请求DTO
 * @Author Auto
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourCreateFromTemplateRequestDTO {
    /**
     * 主工时代码
     */
    @NotBlank(message = "主工时代码不能为空")
    private String mainCode;
    
    /**
     * 主工时描述
     */
    private String mainDescription;
    
    /**
     * 主工时类型（固定为"MAIN"）
     */
    @NotBlank(message = "主工时类型不能为空")
    private String mainType;
    
    /**
     * 子工时列表
     */
    @NotEmpty(message = "子工时列表不能为空")
    @Valid
    private List<SubWorkHourTemplateDTO> subWorkHours;
    
    /**
     * 用法ID
     */
    @NotNull(message = "用法ID不能为空")
    private Long usageId;
    
    /**
     * 备件ID
     */
    @NotNull(message = "备件ID不能为空")
    private Long partId;
    
    /**
     * 创建人
     */
    @NotBlank(message = "创建人不能为空")
    private String creator;
}

