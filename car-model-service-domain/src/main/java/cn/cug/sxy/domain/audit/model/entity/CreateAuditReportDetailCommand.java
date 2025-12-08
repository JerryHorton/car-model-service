package cn.cug.sxy.domain.audit.model.entity;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 创建审核报告详情命令
 * @Author Auto
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateAuditReportDetailCommand {

    /**
     * 审核ID
     */
    private Long auditId;

    /**
     * 审核单号
     */
    private String auditNo;

    /**
     * 审核类型
     */
    private String auditType;

    /**
     * 审核详情（原始JSON字符串）
     */
    private String auditDetails;

    /**
     * 将审核详情解析为 Map
     */
    public Map<String, Object> getAuditDetailsMap() {
        JSONObject jsonObject = parseAuditDetails();
        if (jsonObject == null || jsonObject.isEmpty()) {
            return Collections.emptyMap();
        }
        return jsonObject;
    }

    /**
     * 获取 key 为 "ids" 的 Long 列表
     */
    public List<Long> getAuditDetailIds() {
        JSONObject jsonObject = parseAuditDetails();
        if (jsonObject == null) {
            return Collections.emptyList();
        }
        JSONArray idsArray = jsonObject.getJSONArray("ids");
        if (idsArray == null || idsArray.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> ids = new ArrayList<>(idsArray.size());
        for (int i = 0; i < idsArray.size(); i++) {
            Long value = idsArray.getLong(i);
            if (value != null) {
                ids.add(value);
            }
        }
        return ids;
    }

    private JSONObject parseAuditDetails() {
        if (auditDetails == null || auditDetails.isBlank()) {
            return null;
        }
        return JSON.parseObject(auditDetails);
    }

}

