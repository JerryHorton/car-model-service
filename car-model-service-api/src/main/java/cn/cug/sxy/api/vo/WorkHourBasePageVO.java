package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/25 10:29
 * @Description 工时基础分页VO（主工时列表）
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourBasePageVO extends BasePageVO {

    /**
     * 主工时列表
     */
    private List<WorkHourVO> workHours;

}
