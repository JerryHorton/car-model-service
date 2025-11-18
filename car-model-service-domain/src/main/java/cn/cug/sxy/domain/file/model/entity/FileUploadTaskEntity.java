package cn.cug.sxy.domain.file.model.entity;

import cn.cug.sxy.domain.file.model.valobj.FileUploadStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @version 1.0
 * @Date 2025/9/29 19:27
 * @Description 文件上传任务实体类
 * @Author jerryhotton
 */

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FileUploadTaskEntity {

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
    private FileUploadStatus status;

    public static FileUploadTaskEntity create(String bizId, String fileName) {
        return FileUploadTaskEntity.builder()
                .bizId(bizId)
                .fileName(fileName)
                .status(FileUploadStatus.UPLOADING)
                .build();
    }

    public void uploadSuccess() {
        this.status = FileUploadStatus.UPLOAD_SUCCESS;
    }

    public void uploadFailed() {
        this.status = FileUploadStatus.UPLOAD_FAILED;
    }

}
