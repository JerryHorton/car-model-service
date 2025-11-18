package cn.cug.sxy.domain.workhour.model.valobj;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板分页对象
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatPage {

    /**
     * 工时模板列表
     */
    private List<WorkHourFormatEntity> records;
    /**
     * 总记录数
     */
    private Long total;
    /**
     * 当前页码
     */
    private Integer pageNo;
    /**
     * 每页大小
     */
    private Integer pageSize;

}

