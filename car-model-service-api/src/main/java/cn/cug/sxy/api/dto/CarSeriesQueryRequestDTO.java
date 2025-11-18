package cn.cug.sxy.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车系查询请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesQueryRequestDTO {

    /**
     * 车系编码
     */
    private String code;
    /**
     * 车系名称关键词
     */
    private String nameKeyword;
     /**
     * 车系描述关键词
     */
    private String descriptionKeyword;
    /**
     * 品牌关键词
     */
    private String brand;
    /**
     * 页码
     */
    private Integer pageNo;
    /**
     * 每页大小
     */
    private Integer pageSize;

}

