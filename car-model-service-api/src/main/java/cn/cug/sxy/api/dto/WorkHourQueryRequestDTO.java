package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/9/25 10:28
 * @Description 主工时分页查询请求
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourQueryRequestDTO {

    /**
     * 页码（从1开始）
     */
    @NotNull(message = "页码不能为空")
    private Integer pageNo;
    /**
     * 每页大小
     */
    @NotNull(message = "每页大小不能为空")
    private Integer pageSize;
    /**
     * 工时使用ID
     */
    @NotNull(message = "用法ID不能为空")
    private Long usageId;
    /**
     * 工时代码（前缀/模糊匹配）
     */
    private String codeKeyword;
    /**
     * 状态过滤（可选）：ENABLED/DISABLED
     */
    private String status;

}
