package cn.cug.sxy.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板查询请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatQueryRequestDTO {

    /**
     * 描述关键词
     */
    private String description;
    /**
     * 代码关键词
     */
    private String codeKeyword;
    /**
     * 工时类型
     */
    private String type;
    /**
     * 状态
     */
    private String status;
    /**
     * 页码
     */
    private Integer pageNo = 1;
    /**
     * 每页大小
     */
    private Integer pageSize = 10;

}

