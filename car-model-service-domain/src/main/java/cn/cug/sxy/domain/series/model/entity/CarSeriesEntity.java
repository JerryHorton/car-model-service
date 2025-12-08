package cn.cug.sxy.domain.series.model.entity;

import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.SeriesCode;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/7/21 15:08
 * @Description 车型系列实体
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesEntity {

    /**
     * 系列ID
     */
    private SeriesId id;
    /**
     * 车型系列编码，唯一
     */
    private SeriesCode seriesCode;
    /**
     * 品牌名称
     */
    private Brand brand;
    /**
     * 车型系列名称
     */
    private String seriesName;
    /**
     * 车型系列描述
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

    public static CarSeriesEntity create(
            SeriesCode seriesCode,
            Brand brand,
            String seriesName,
            String description) {

        if (seriesCode == null) {
            throw new IllegalArgumentException("Series Code is required");
        }
        if (brand == null) {
            throw new IllegalArgumentException("Brand is required");
        }
        if (seriesName == null || seriesName.isEmpty()) {
            throw new IllegalArgumentException("Series Name is required");
        }
        if (description == null || description.isEmpty()) {
            throw new IllegalArgumentException("Description is required");
        }

        return CarSeriesEntity.builder()
                .seriesCode(seriesCode)
                .brand(brand)
                .seriesName(seriesName)
                .description(description)
                .editStatus("NORMAL")
                .currentEditor(null)
                .build();
    }

    public CarSeriesEntity update(SeriesCode seriesCode, Brand brand, String seriesName, String description) {
        if (seriesCode != null) {
            this.seriesCode = seriesCode;
        }
        if (brand != null) {
            this.brand = brand;
        }
        if (seriesName != null) {
            this.seriesName = seriesName;
        }
        if (description != null) {
            this.description = description;
        }

        return this;
    }

}
