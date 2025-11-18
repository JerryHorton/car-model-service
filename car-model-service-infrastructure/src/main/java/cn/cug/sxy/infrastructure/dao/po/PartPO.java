package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/8/27 11:28
 * @Description 备件持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class PartPO extends BasePO {

    /**
     * 主键ID
     */
    private Long id;
    /**
     * 备件编码
     */
    private String partCode;
    /**
     * 备件名称
     */
    private String partName;
    /**
     * 备注
     */
    private String remark;

}
