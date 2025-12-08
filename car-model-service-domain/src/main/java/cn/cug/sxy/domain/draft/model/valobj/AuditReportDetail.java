package cn.cug.sxy.domain.draft.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核报告详情
 * @Author Auto
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditReportDetail {

    /**
     * ID
     */
    private Long id;

    /**
     * 展示标题（例如：更改明细—车系修改）
     */
    private String title;

    /**
     * 审核ID
     */
    private Long auditId;

    /**
     * 审核编号
     */
    private String auditNo;

    /**
     * 审核类型
     */
    private String auditType;

    /**
     * 审核报告基础数据
     */
    private String reportBaseData;

    /**
     * 审核报告业务数据（差异详情JSON）
     */
    private String reportBusinessData;

    /**
     * 审核流程历史
     */
    private String auditFlowHistory;

    /**
     * 额外信息
     */
    private String extraInfo;

}

