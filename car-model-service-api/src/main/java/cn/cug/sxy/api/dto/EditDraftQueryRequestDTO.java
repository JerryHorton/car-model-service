package cn.cug.sxy.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/17 13:59
 * @Description 查询工时模版草稿请求参数
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EditDraftQueryRequestDTO {

    /**
     * 页码
     */
    private Integer pageNo = 1;
    /**
     * 每页大小
     */
    private Integer pageSize = 10;
    /**
     * 草稿类型
     */
    private String opType;

}
