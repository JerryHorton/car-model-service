package cn.cug.sxy.domain.audit.service;

import cn.cug.sxy.domain.audit.model.valobj.AuditDiffResult;
import cn.cug.sxy.domain.audit.model.valobj.DiffDetail;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核差异对比服务接口
 * @Author Auto
 */
public interface IAuditDiffService {

    /**
     * 生成差异详情列表
     *
     * @param command 审核报告详情命令
     * @return 差异详情列表（JSON字符串）
     */
    String generateDiffJson(CreateAuditReportDetailCommand command);

    /**
     * 生成差异详情列表（返回对象）
     *
     * @param command 审核报告详情命令
     * @return 差异详情列表
     */
    List<? extends DiffDetail> generateDiff(CreateAuditReportDetailCommand command);

    /**
     * 生成完整差异结果（包含标题和差异列表）
     *
     * @param command 审核报告详情命令
     * @return 差异结果
     */
    AuditDiffResult generateDiffResult(CreateAuditReportDetailCommand command);

}

