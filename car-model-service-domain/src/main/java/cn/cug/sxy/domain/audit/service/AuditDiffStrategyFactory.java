package cn.cug.sxy.domain.audit.service;

import cn.cug.sxy.types.exception.AppException;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核差异对比策略工厂
 * @Author Auto
 */
@Component
public class AuditDiffStrategyFactory {

    private final List<IAuditDiffStrategy> strategies;

    public AuditDiffStrategyFactory(List<IAuditDiffStrategy> strategies) {
        this.strategies = strategies;
    }

    /**
     * 根据审核类型获取策略
     *
     * @param auditType 审核类型
     * @return 策略实例
     * @throws AppException 如果找不到对应的策略
     */
    public IAuditDiffStrategy getStrategy(String auditType) {
        if (auditType == null) {
            throw new AppException("审核类型不能为空");
        }
        // 遍历所有策略，找到支持的
        for (IAuditDiffStrategy strategy : strategies) {
            if (strategy.supports(auditType)) {
                return strategy;
            }
        }
        throw new AppException("未找到审核类型对应的策略: " + auditType);
    }

}

