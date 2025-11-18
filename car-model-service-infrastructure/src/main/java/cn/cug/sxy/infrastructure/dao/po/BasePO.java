package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/10/15 09:17
 * @Description 基础持久化对象
 * @Author jerryhotton
 */

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class BasePO {

    /**
     * 自增ID
     */
    private Long id;
    /**
     * 状态
     */
    private String status;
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
    private String editStatus;
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

}
