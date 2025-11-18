package cn.cug.sxy.domain.draft.model.valobj;

import lombok.*;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/10/16 14:15
 * @Description 编辑锁信息值对象
 * @Author jerryhotton
 */


@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EditLockInfo {

    /**
     * 锁持有者
     */
    private String lockHolder;
    /**
     * 锁过期时间
     */
    private LocalDateTime expireTime;

}
