package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/7/21 15:03
 * @Description 车型系列持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesPO extends BasePO {

    /**
     * 车型系列编码，唯一
     */
    private String seriesCode;
    /**
     * 车型系列名称
     */
    private String seriesName;
    /**
     * 品牌名称
     */
    private String brand;
    /**
     * 车型系列描述
     */
    private String description;

}
