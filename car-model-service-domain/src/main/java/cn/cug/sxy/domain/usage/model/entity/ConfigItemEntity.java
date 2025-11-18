package cn.cug.sxy.domain.usage.model.entity;

import cn.cug.sxy.domain.usage.model.valobj.ConfigCategoryId;
import cn.cug.sxy.domain.usage.model.valobj.ConfigItemId;
import cn.cug.sxy.types.common.BaseEntity;
import cn.cug.sxy.types.enums.Status;
import lombok.*;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/8/5 19:41
 * @Description 配置项实体
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class ConfigItemEntity extends BaseEntity {

    /**
     * 配置项ID
     */
    private ConfigItemId id;
    /**
     * 配置类别ID
     */
    private ConfigCategoryId categoryId;
    /**
     * 配置项编码
     * 全局唯一，如：BATTERY_39KWH、MOTOR_TZ220XSP01
     */
    private String itemCode;
    /**
     * 配置项名称
     * 用于显示的友好名称，如：39kWh电池包、Tz220XSP01电机
     */
    private String itemName;
    /**
     * 配置值
     * 具体的配置值，如：39kWh、Tz220XSP01
     */
    private String itemValue;

    /**
     * 创建配置项
     *
     * @param categoryId 配置类别ID
     * @param itemCode   配置项编码
     * @param itemName   配置项名称
     * @param itemValue  配置值
     * @param creator    创建人
     * @return 配置项实体
     */
    public static ConfigItemEntity create(ConfigCategoryId categoryId, String itemCode,
                                          String itemName, String itemValue, String creator) {
        return ConfigItemEntity.builder()
                .categoryId(categoryId)
                .itemCode(itemCode)
                .itemName(itemName)
                .itemValue(itemValue)
                .status(Status.ENABLED)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    /**
     * 更新配置项信息
     *
     * @param itemName  配置项名称
     * @param itemValue 配置值
     */
    public void update(String itemName, String itemValue) {
        this.itemName = itemName;
        this.itemValue = itemValue;
        this.setUpdatedTime(LocalDateTime.now());
    }

    /**
     * 启用配置项
     */
    public void enable() {
        this.setStatus(Status.ENABLED);
        this.setUpdatedTime(LocalDateTime.now());
    }

    /**
     * 禁用配置项
     */
    public void disable() {
        this.setStatus(Status.DISABLED);
        this.setUpdatedTime(LocalDateTime.now());
    }

    /**
     * 检查是否可用
     *
     * @return 是否可用
     */
    public boolean isEnabled() {
        return Status.ENABLED.equals(this.getStatus());
    }

    public void delete() {
        this.setStatus(Status.DELETED);
        this.setUpdatedTime(LocalDateTime.now());
    }

}
