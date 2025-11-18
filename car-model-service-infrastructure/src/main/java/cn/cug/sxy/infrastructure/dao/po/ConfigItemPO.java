package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/8/5 18:32
 * @Description 配置项持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class ConfigItemPO extends BasePO {

    /**
     * 配置类别ID
     */
    private Long categoryId;
    /**
     * 配置项编码
     */
    private String itemCode;
    /**
     * 配置项名称
     */
    private String itemName;
    /**
     * 配置值
     */
    private String itemValue;

}
