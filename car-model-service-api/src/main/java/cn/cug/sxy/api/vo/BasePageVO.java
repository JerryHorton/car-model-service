package cn.cug.sxy.api.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/10/22 10:08
 * @Description 基础分页VO类，包含分页信息和总记录数
 * @Author jerryhotton
 */

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class BasePageVO {

    /**
     * 当前页码
     */
    private Integer pageNo;
    /**
     * 每页大小
     */
    private Integer pageSize;
    /**
     * 总记录数
     */
    private Long total;
    /**
     * 总页数
     */
    private Integer totalPages;

}
