package cn.cug.sxy.domain.series.model.valobj;

import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/21
 * @Description 车系分页值对象
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CarSeriesPage {

    /**
     * 车系列表
     */
    private List<CarSeriesEntity> series;
    /**
     * 总记录数
     */
    private Long total;
    /**
     * 总页数
     */
    private Integer totalPages;
    /**
     * 当前页码
     */
    private Integer currentPage;

}

