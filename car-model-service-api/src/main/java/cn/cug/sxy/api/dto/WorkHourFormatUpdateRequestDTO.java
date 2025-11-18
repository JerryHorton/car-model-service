package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板更新请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatUpdateRequestDTO {

    /**
     * 工时模板ID
     */
    @NotNull(message = "工时模板ID不能为空")
    private Long workHourFormatId;
    /**
     * 工时代码
     */
    private String code;
    /**
     * 工时描述
     */
    private String description;
    /**
     * 工时类型
     */
    private String type;
    /**
     * 状态
     */
    private String status;

}

