package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/7/28 08:57
 * @Description 系统分组持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class SystemGroupPO extends BasePO {

    /**
     * 自增ID
     */
    private Long id;
    /**
     * 归属系统大类编码
     */
    private Long categoryId;
    /**
     * 系统分组编码
     */
    private String groupCode;
    /**
     * 系统分组名称
     */
    private String groupName;
    /**
     * 系统分组英文名称
     */
    private String groupNameEn;
    /**
     * 排序
     */
    private Integer sortOrder;

}
