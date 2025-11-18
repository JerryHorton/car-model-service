package cn.cug.sxy.infrastructure.dao.po;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/9/29 14:36
 * @Description 文件上传任务PO
 * @Author jerryhotton
 */

@Data
public class FileUploadTaskPO {

    /**
     * 主键ID
     */
    private Long id;
    /**
     * 业务ID
     */
    private String bizId;
    /**
     * 文件名
     */
    private String fileName;
    /**
     * 状态
     */
    private String status;
    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;

}
