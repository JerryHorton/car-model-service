package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板创建请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatCreateRequestDTO {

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
     * 工时类型
     */
    @NotBlank(message = "工时类型不能为空")
    private String type;
    /**
     * 创建人
     */
    @NotBlank(message = "创建人不能为空")
    private String creator;

}

