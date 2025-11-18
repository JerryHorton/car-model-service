package cn.cug.sxy.domain.workhour.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板批量上传结果实体
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorkHourFormatBatchUploadResultEntity {

    /**
     * 行号
     */
    private Integer rowNumber;
    /**
     * 工时代码
     */
    private String code;
    /**
     * 工时描述
     */
    private String description;
    /**
     * 工时类型
     */
    private String type;
    /**
     * 是否成功
     */
    private Boolean success;
    /**
     * 错误信息
     */
    private String errorMessage;

}

