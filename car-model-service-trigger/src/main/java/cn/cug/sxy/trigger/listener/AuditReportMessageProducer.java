package cn.cug.sxy.trigger.listener;

import cn.cug.sxy.domain.draft.model.valobj.AuditReportDetail;
import cn.cug.sxy.types.enums.AuditTypeEnum;
import com.alibaba.fastjson2.JSON;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Component;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核报告消息发送者
 * @Author jerryhotton
 */
@Slf4j
@Component
public class AuditReportMessageProducer {

    private final RocketMQTemplate rocketMQTemplate;

    // Topic名称，需要根据实际情况配置
    private static final String AUDIT_REPORT_TOPIC = "audit-flowable-topic";

    public AuditReportMessageProducer(RocketMQTemplate rocketMQTemplate) {
        this.rocketMQTemplate = rocketMQTemplate;
    }

    /**
     * 发送审核报告详情消息
     *
     * @param auditReportDetail 审核报告详情
     */
    public void sendAuditReportDetail(AuditReportDetail auditReportDetail) {
        try {
            // 根据审核类型获取Tag
            String tag = getTagByAuditType(auditReportDetail.getAuditType());
            // 转换为JSON
            String message = JSON.toJSONString(auditReportDetail);
            // 发送消息
            rocketMQTemplate.convertAndSend(AUDIT_REPORT_TOPIC + ":" + tag, message);
            log.info("发送审核报告详情消息成功，auditId={}, auditNo={}, auditType={}, tag={}",
                    auditReportDetail.getAuditId(), auditReportDetail.getAuditNo(),
                    auditReportDetail.getAuditType(), tag);
        } catch (Exception e) {
            log.error("发送审核报告详情消息失败，auditReportDetail={}", auditReportDetail, e);
            throw new RuntimeException("发送审核报告详情消息失败", e);
        }
    }

    /**
     * 根据审核类型获取Tag
     */
    private String getTagByAuditType(String auditType) {
        return "auditReport";
        /*try {
            AuditTypeEnum auditTypeEnum = AuditTypeEnum.of(auditType);
            return auditTypeEnum.getTag();
        } catch (IllegalArgumentException e) {
            log.warn("未找到审核类型对应的Tag，使用默认Tag，auditType={}", auditType);
            return "car"; // 默认Tag
        }*/
    }

}

