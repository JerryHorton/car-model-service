package cn.cug.sxy.domain.file.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @version 1.0
 * @Date 2025/9/29 10:07
 * @Description 文件上传状态
 * @Author jerryhotton
 */

@Getter
@AllArgsConstructor
public enum FileUploadStatus {

    /**
     * 上传中
     */
    UPLOADING("UPLOADING", "上传中"),
    /**
     * 上传成功
     */
    UPLOAD_SUCCESS("UPLOAD_SUCCESS", "上传成功"),
    /**
     * 上传失败
     */
    UPLOAD_FAILED("UPLOAD_FAILED", "上传失败");

    private final String code;
    private final String info;

    public static FileUploadStatus fromCode(String code) {
        switch (code) {
            case "UPLOADING":
                return UPLOADING;
            case "UPLOAD_SUCCESS":
                return UPLOAD_SUCCESS;
            case "UPLOAD_FAILED":
                return UPLOAD_FAILED;
            default:
                throw new IllegalArgumentException("Invalid FileUploadStatus code: " + code);
        }
    }

}
