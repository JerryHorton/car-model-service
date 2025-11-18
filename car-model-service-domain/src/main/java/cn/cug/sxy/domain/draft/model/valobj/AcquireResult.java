package cn.cug.sxy.domain.draft.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/16 09:12
 * @Description 获取编辑预占结果值对象
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AcquireResult {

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
