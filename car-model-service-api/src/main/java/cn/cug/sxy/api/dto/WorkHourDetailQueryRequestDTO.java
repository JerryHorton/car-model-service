package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @version 1.0
 * @Date 2025/9/26 14:25
 * @Description 查询工时详情请求DTO
 * @Author jerryhotton
 */

@Data
public class WorkHourDetailQueryRequestDTO {

    /**
     * 工时ID
     */
    @NotNull(message = "工时ID不能为空")
    private Long workHourId;
    /**
     * 是否查询草稿
     */
    private Boolean isDraft;

}
