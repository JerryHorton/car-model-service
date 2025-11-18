package cn.cug.sxy.api.dto;

import lombok.Data;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 查询工时模板详情请求DTO
 * @Author jerryhotton
 */

@Data
public class WorkHourFormatDetailQueryRequestDTO {
    
    /**
     * 工时模板ID
     */
    private Long workHourFormatId;
    
    /**
     * 是否合并草稿数据
     */
    private Boolean isDraft;
    
}

