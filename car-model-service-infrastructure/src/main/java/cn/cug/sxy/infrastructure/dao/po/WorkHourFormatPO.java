package cn.cug.sxy.infrastructure.dao.po;

import lombok.*;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatPO extends BasePO {

    /**
     * 工时代码
     */
    private String code;
    /**
     * 工时描述
     */
    private String description;
    /**
     * 工时类型
     */
    private String type;

}
