package cn.cug.sxy.infrastructure.minio;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * @version 1.0
 * @Date 2025/8/4 19:45
 * @Description 文件存储服务接口
 * @Author jerryhotton
 */

public interface IMinIOService {

    /**
     * 上传工时批量上传模板
     *
     * @param filePath   文件路径
     * @param objectName 对象名称（用于生成文件路径）
     */
    void uploadFile(Path filePath, String objectName, String contentType);

    /**
     * 上传文件
     *
     * @param file       文件
     * @param objectName 对象名称（用于生成文件路径）
     */
    void uploadFile(MultipartFile file, String objectName);

    /**
     * 下载文件
     *
     * @param objectName 对象名称
     * @return 文件字节数组
     * @throws IOException 读取异常
     */
    byte[] downloadFile(String objectName) throws IOException;

    /**
     * 删除文件
     *
     * @param objectName 对象名称
     * @return 是否删除成功
     */
    boolean deleteFile(String objectName);

    /**
     * 生成预签名URL
     *
     * @param path           文件路径
     * @param expiryDuration 过期时间
     * @param timeUnit       时间单位
     * @return 预签名URL
     */
    String generatePresignedUrl(String path, int expiryDuration, TimeUnit timeUnit);

    /**
     * 获取工时模板信息
     *
     * @param objectName 对象名称
     * @return 文件信息
     */
    String getFileInfo(String objectName);

    /**
     * 检查文件是否存在
     *
     * @param objectName 对象名称
     * @return 是否存在
     */
    boolean isExists(String objectName);

}
