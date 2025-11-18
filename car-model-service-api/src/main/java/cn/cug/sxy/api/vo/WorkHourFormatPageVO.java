package cn.cug.sxy.api.vo;

import lombok.*;
import lombok.experimental.SuperBuilder;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板分页视图对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatPageVO extends BasePageVO {

    /**
     * 工时模板列表
     */
    private List<WorkHourFormatVO> records;

}

