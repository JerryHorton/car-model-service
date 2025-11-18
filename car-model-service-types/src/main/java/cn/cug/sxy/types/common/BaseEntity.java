package cn.cug.sxy.types.common;

import cn.cug.sxy.types.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/10/15 13:45
 * @Description 基础实体类
 * @Author jerryhotton
 */

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class BaseEntity {

    /**
     * 状态
     */
    private Status status;
    /**
     * 创建人
     */
    private String creator;
    /**
     * 当前编辑人
     */
    private String currentEditor;
    /**
     * 编辑状态
     */
    private Status editStatus;
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

}
