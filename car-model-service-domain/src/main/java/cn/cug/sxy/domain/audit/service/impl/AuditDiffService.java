package cn.cug.sxy.domain.audit.service.impl;

import cn.cug.sxy.domain.audit.model.valobj.AuditDiffResult;
import cn.cug.sxy.domain.audit.model.valobj.DiffDetail;
import cn.cug.sxy.domain.audit.service.AuditDiffStrategyFactory;
import cn.cug.sxy.domain.audit.service.IAuditDiffService;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;
import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核差异对比服务实现
 * @Author Auto
 */
@Slf4j
@Service
public class AuditDiffService implements IAuditDiffService {

    private final AuditDiffStrategyFactory strategyFactory;

    public AuditDiffService(AuditDiffStrategyFactory strategyFactory) {
        this.strategyFactory = strategyFactory;
    }

    @Override
    public String generateDiffJson(CreateAuditReportDetailCommand command) {
        AuditDiffResult result = generateDiffResult(command);
        return JSON.toJSONString(result.getDiffDetails());
    }

    @Override
    public List<? extends DiffDetail> generateDiff(CreateAuditReportDetailCommand command) {
        return generateDiffResult(command).getDiffDetails();
    }

    @Override
    public AuditDiffResult generateDiffResult(CreateAuditReportDetailCommand command) {
        if (command == null || command.getAuditType() == null) {
            log.warn("审核报告详情命令为空或审核类型为空");
            return AuditDiffResult.builder()
                    .title("更改明细")
                    .diffDetails(Collections.emptyList())
                    .build();
        }
        try {
            // 根据审核类型获取对应的策略
            var strategy = strategyFactory.getStrategy(command.getAuditType());
            // 生成差异详情
            List<? extends DiffDetail> diffDetails = strategy.generateDiff(command);
            String title = strategy.generateTitle();
            List<DiffDetail> normalized = diffDetails == null
                    ? Collections.emptyList()
                    : new ArrayList<>(diffDetails);

            return AuditDiffResult.builder()
                    .title(title)
                    .diffDetails(normalized)
                    .build();
        } catch (Exception e) {
            log.error("生成差异详情失败，auditType={}, auditDetails={}",
                    command.getAuditType(), command.getAuditDetailIds(), e);
            return AuditDiffResult.builder()
                    .title("更改明细")
                    .diffDetails(Collections.emptyList())
                    .build();
        }
    }

}

