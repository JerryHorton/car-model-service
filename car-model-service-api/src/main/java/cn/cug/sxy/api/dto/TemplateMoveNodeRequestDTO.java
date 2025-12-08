package cn.cug.sxy.api.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @version 1.0
 * @Date 2025/7/30 10:51
 * @Description 移动节点请求DTO
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TemplateMoveNodeRequestDTO implements Serializable {

    /**
     * 节点ID
     */
    @NotNull(message = "节点ID不能为空")
    private Long nodeId;
    /**
     * 新父节点ID（可选，为null表示移动为根节点）
     */
    private Long newParentId;
    /**
     * 排序序号
     */
    @NotNull(message = "排序序号不能为空")
    private Integer sortOrder;

}
