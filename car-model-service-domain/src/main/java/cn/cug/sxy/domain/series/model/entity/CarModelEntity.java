package cn.cug.sxy.domain.series.model.entity;

import cn.cug.sxy.domain.series.model.valobj.ModelCode;
import cn.cug.sxy.domain.series.model.valobj.ModelId;
import cn.cug.sxy.domain.series.model.valobj.PowerType;
import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import cn.cug.sxy.types.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/7/21 19:12
 * @Description 车型实体
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarModelEntity {

    /**
     * 车型ID
     */
    private ModelId id;
    /**
     * 车型编码
     */
    private ModelCode modelCode;
    /**
     * 车型名称
     */
    private String modelName;
    /**
     * 品牌名称
     */
    private Brand brand;
    /**
     * 动力类型，例如"汽油"、"柴油"、"混合动力"、"纯电动"等
     */
    private PowerType powerType;
    /**
     * 车型状态，包括"启用"、"禁用"、"删除"三种状态
     */
    private Status status;
    /**
     * 车型系列ID
     */
    private SeriesId seriesId;
    /**
     * 车型图标文件路径
     */
    private String iconPath;
    /**
     * 业务ID（标识图标文件上传任务）
     */
    private String bizId;
    /**
     * 车型描述
     */
    private String description;
    /**
     * 创建人
     */
    private String creator;
    /**
     * 当前编辑人
     */
    private String currentEditor;
    /**
     * 编辑状态
     */
    private String editStatus;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

    public static CarModelEntity create(
            String bizId,
            ModelCode modelCode,
            Brand brand,
            PowerType powerType,
            SeriesId seriesId,
            String modelName,
            String iconPath,
            String description,
            String creator) {

        // 验证必填字段
        if (bizId == null || bizId.trim().isEmpty()) {
            throw new IllegalArgumentException("Biz ID is required");
        }
        if (modelCode == null) {
            throw new IllegalArgumentException("Model code is required");
        }
        if (brand == null) {
            throw new IllegalArgumentException("Brand is required");
        }
        if (powerType == null) {
            throw new IllegalArgumentException("Power type is required");
        }
        if (seriesId == null) {
            throw new IllegalArgumentException("Series ID is required");
        }
        if (modelName == null || modelName.trim().isEmpty()) {
            throw new IllegalArgumentException("Model name is required");
        }

        return CarModelEntity.builder()
                .bizId(bizId)
                .modelCode(modelCode)
                .brand(brand)
                .powerType(powerType)
                .status(Status.ENABLED) // 新创建的车型默认为可用状态
                .seriesId(seriesId)
                .modelName(modelName)
                .iconPath(iconPath)
                .description(description)
                .creator(creator)
                .editStatus("NORMAL")
                .currentEditor(null)
                .build();
    }

    /**
     * 更新车型信息
     */
    public void update(String modelCode, String modelName, String powerType, String status, String description, String bizId) {
        this.modelCode = StringUtils.isBlank(modelCode) ? this.modelCode : new ModelCode(modelCode);
        this.modelName = modelName;
        this.powerType = StringUtils.isBlank(powerType) ? this.powerType : PowerType.fromCode(powerType);
        this.status = StringUtils.isBlank(status) ? this.status : Status.fromCode(status);
        this.description = description;
        this.bizId = bizId;
    }

    /**
     * 发布车型
     * 只有待发布状态的车型才能发布
     */
    public void enable() {
        this.status = Status.ENABLED;
    }

    /**
     * 禁用车型
     * 只有启用状态的车型才能禁用
     */
    public void disable() {
        this.status = Status.DISABLED;
    }

    /**
     * 删除车型
     */
    public void delete() {
        this.status = Status.DELETED;
    }

}
