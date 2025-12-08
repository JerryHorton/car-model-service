package cn.cug.sxy.domain.audit.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/11/19 16:40
 * @Description 审核差异结果（包含标题与差异明细）
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AuditDiffResult {

    /**
     * 展示标题（例如：更改明细—车系修改）
     */
    private String title;

    /**
     * 差异详情列表
     */
    private List<DiffDetail> diffDetails;

}
