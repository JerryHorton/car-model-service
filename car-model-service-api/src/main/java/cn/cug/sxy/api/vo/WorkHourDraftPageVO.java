package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/17 14:24
 * @Description 工时草稿分页VO
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourDraftPageVO extends BasePageVO {

    /**
     * 工时模板草稿列表
     */
    private List<WorkHourDraftVO> workHourDrafts;

}
