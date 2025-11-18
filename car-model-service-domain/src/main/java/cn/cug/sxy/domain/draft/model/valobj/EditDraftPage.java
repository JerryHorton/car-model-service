package cn.cug.sxy.domain.draft.model.valobj;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/17 14:13
 * @Description 编辑草稿分页VO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EditDraftPage {

    /**
     * 编辑草稿分页结果列表
     */
    private List<EditDraftEntity> editDrafts;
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
