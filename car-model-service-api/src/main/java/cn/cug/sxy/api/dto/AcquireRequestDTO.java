package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * @version 1.0
 * @Date 2025/9/18 09:11
 * @Description 预占编辑锁请求参数
 * @Author jerryhotton
 */

@Data
public class AcquireRequestDTO {

    /**
     * 业务类型
     */
    @NotNull(message = "bizType不能为空")
    private String bizType;
    /**
     * 业务键
     */
    @NotNull(message = "bizKey不能为空")
    private Long bizKey;
    /**
     * 超时时间（单位：分钟）
     */
    private Long ttl;

}
