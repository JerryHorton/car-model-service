package cn.cug.sxy.test.domain.audit;

import cn.cug.sxy.domain.audit.service.IAuditDiffService;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;
import com.alibaba.fastjson2.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.Map;

/**
 * @version 1.0
 * @Date 2025/11/19 14:16
 * @Description
 * @Author jerryhotton
 */

@Slf4j
@SpringBootTest
public class AuditDiffServiceTest {

    @Resource
    private IAuditDiffService auditDiffService;

    @Test
    void generateDiffJson_shouldReturnJsonFromStrategy() {

        CreateAuditReportDetailCommand command = CreateAuditReportDetailCommand.builder()
                .auditId(1L)
                .auditNo("AUDIT-001")
                .auditType("car_series")
                .auditDetails(JSON.toJSONString(Map.of("ids", List.of(92L, 95L))))
                .build();
        String resultJson = auditDiffService.generateDiffJson(command);

        log.info("Generated JSON: {}", resultJson);
    }

}
