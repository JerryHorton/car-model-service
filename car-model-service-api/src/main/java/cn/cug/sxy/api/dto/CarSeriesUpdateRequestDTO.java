package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车系更新请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesUpdateRequestDTO {

    /**
     * 车系ID
     */
    @NotNull(message = "车系ID不能为空")
    private Long seriesId;
    /**
     * 车系编码
     */
    @NotBlank(message = "车系编码不能为空")
    private String seriesCode;
    /**
     * 品牌名称
     */
    @NotBlank(message = "品牌名称不能为空")
    private String brand;
    /**
     * 车系名称
     */
    @NotBlank(message = "车系名称不能为空")
    private String seriesName;
    /**
     * 车系描述
     */
    private String description;

}

