package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/9/23 09:43
 * @Description 工时草稿VO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourDraftVO {

    /**
     * 工时草稿ID
     */
    private Long id;
    /**
     * 工时VO
     */
    private WorkHourVO workHourVO;

}
