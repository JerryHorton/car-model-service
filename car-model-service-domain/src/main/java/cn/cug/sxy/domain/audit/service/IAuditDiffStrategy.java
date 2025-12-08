package cn.cug.sxy.domain.audit.service;

import cn.cug.sxy.domain.audit.model.valobj.DiffDetail;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核差异对比策略接口
 * @Author Auto
 */
public interface IAuditDiffStrategy {

    /**
     * 判断是否支持该审核类型
     *
     * @param auditType 审核类型
     * @return 是否支持
     */
    boolean supports(String auditType);

    /**
     * 生成差异详情列表
     *
     * @param command 审核报告详情命令
     * @return 差异详情列表
     */
    List<? extends DiffDetail> generateDiff(CreateAuditReportDetailCommand command);

    /**
     * 生成标题（可根据业务类型和差异数据自定义）
     */
    default String generateTitle() {
        return "更改明细";
    }

}

