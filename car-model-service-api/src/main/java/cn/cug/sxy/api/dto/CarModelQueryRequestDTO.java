package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车型查询请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarModelQueryRequestDTO {

    /**
     * 车系ID
     */
    @NotNull(message = "车系ID不能为空")
    private Long seriesId;
    /**
     * 车型编码
     */
    private String code;
    /**
     * 车型名称关键词
     */
    private String nameKeyword;
    /**
     * 车型描述关键词
     */
    private String descriptionKeyword;
    /**
     * 品牌关键词
     */
    private String brand;
    /**
     * 动力类型
     */
    private String powerType;
    /**
     * 状态
     */
    private String status;
    /**
     * 页码
     */
    @NotNull(message = "页码不能为空")
    private Integer pageNo;
    /**
     * 每页大小
     */
    @NotNull(message = "每页大小不能为空")
    private Integer pageSize;

}

