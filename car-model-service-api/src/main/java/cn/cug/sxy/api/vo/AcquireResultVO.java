package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/18 09:13
 * @Description 预占编辑锁结果VO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AcquireResultVO {

    /**
     * 是否成功
     */
    private boolean success;
    /**
     * 会话ID
     */
    private Long sessionId;
    /**
     * 锁持有者
     */
    private String lockHolder;
    /**
     * 加锁人显示名称
     */
    private String lockedHolderDisplayName;
    /**
     * 过期时间
     */
    private LocalDateTime expireTime;

}
