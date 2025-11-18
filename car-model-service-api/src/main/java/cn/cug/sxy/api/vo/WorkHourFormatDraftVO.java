package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板草稿VO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatDraftVO {

    /**
     * 工时模板草稿ID
     */
    private Long id;
    /**
     * 工时模板VO
     */
    private WorkHourFormatVO workHourFormatVO;

}

