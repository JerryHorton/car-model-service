package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/11/4 10:48
 * @Description 模板编辑状态请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TemplateEditStatusRequestDTO {

    /**
     * 模板ID
     */
    @NotNull(message = "模板ID不能为空")
    private Long templateId;
    /**
     * 编辑状态
     */
    @NotNull(message = "编辑状态不能为空")
    private String status;

}
