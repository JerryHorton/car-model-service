package cn.cug.sxy.trigger.listener;

import cn.cug.sxy.domain.audit.model.valobj.AuditDiffResult;
import cn.cug.sxy.domain.audit.service.IAuditDiffService;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;
import cn.cug.sxy.domain.draft.model.valobj.AuditReportDetail;
import com.alibaba.fastjson2.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 审核报告消费者（统一处理所有审核类型的消息）
 * @Author jerryhotton
 */
@Slf4j
@Component
@RocketMQMessageListener(
        topic = "audit-flowable-topic",
        selectorExpression = "car",
        consumerGroup = "carAuditReportConsumerGroup"
)
@RequiredArgsConstructor
public class AuditReportConsumer implements RocketMQListener<String> {

    private final IAuditDiffService auditDiffService;
    private final AuditReportMessageProducer messageProducer;

    @Override
    public void onMessage(String message) {
        log.info("接收到审核报告消息: {}", message);
        try {
            // 解析消息
            CreateAuditReportDetailCommand command = JSON.parseObject(message, CreateAuditReportDetailCommand.class);
            // 参数校验
            if (command.getAuditId() == null || command.getAuditNo() == null || command.getAuditType() == null) {
                log.warn("审核报告消息参数不完整: {}", message);
                return;
            }
            // 生成差异结果
            AuditDiffResult diffResult = auditDiffService.generateDiffResult(command);
            String diffJson = JSON.toJSONString(diffResult.getDiffDetails());
            // 构建审核报告详情
            AuditReportDetail auditReportDetail = AuditReportDetail.builder()
                    .auditId(command.getAuditId())
                    .auditNo(command.getAuditNo())
                    .auditType(command.getAuditType())
                    .title(diffResult.getTitle())
                    .reportBusinessData(diffJson) // 差异详情JSON
                    .build();
            // 发送消息回去
            messageProducer.sendAuditReportDetail(auditReportDetail);
            log.info("处理审核报告消息成功，auditId={}, auditNo={}, auditType={}",
                    command.getAuditId(), command.getAuditNo(), command.getAuditType());
        } catch (Exception e) {
            log.error("处理审核报告消息失败: {}", message, e);
            // 可以根据需要实现重试或死信队列逻辑
        }
    }

}

