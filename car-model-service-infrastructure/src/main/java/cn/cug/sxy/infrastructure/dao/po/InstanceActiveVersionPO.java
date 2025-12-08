package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例启用版本映射持久化对象
 * @Author Auto
 */
@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class InstanceActiveVersionPO extends BasePO {

    /**
     * 主键ID
     */
    private Long id;

    /**
     * 实例编码
     */
    private String instanceCode;

    /**
     * 当前启用的实例版本ID
     */
    private Long activeInstanceId;

    /**
     * 当前启用的版本号
     */
    private String activeVersion;

}

