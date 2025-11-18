package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/7/28 08:56
 * @Description 系统大类持久化对象
 * @Author jerryhotton
 */


@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class SystemCategoryPO extends BasePO {

    /**
     * 系统大类编码
     */
    private String categoryCode;
    /**
     * 系统大类名称
     */
    private String categoryName;
    /**
     * 系统大类英文名称
     */
    private String categoryNameEn;
    /**
     * 排序
     */
    private Integer sortOrder;

}
