package cn.cug.sxy.domain.audit.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 车型差异详情
 * @Author jerryhotton
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CarModelDiffDetail extends DiffDetail {

    /**
     * 车型编码
     */
    private String modelCode;

    /**
     * 品牌
     */
    private String brand;

    /**
     * 动力类型
     */
    private String powerType;

    /**
     * 车型名称
     */
    private String modelName;

    /**
     * 车系ID
     */
    private Long seriesId;

    /**
     * 车型描述
     */
    private String description;

    /**
     * 状态
     */
    private String status;

    /**
     * 图标路径
     */
    private String iconPath;

}

