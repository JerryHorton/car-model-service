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
 * @Description 车系差异详情
 * @Author jerryhotton
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CarSeriesDiffDetail extends DiffDetail {

    /**
     * 车系编码
     */
    private String seriesCode;

    /**
     * 品牌
     */
    private String brand;

    /**
     * 车系名称
     */
    private String seriesName;

    /**
     * 车系描述
     */
    private String description;

}

