package cn.cug.sxy.domain.workhour.model.valobj;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/9/25 10:34
 * @Description 工时分页结果值对象
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourPage {

    /**
     * 工时分页结果列表
     */
    private List<WorkHourEntity> workHours;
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
