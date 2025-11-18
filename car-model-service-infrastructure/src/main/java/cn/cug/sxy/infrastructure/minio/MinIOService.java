package cn.cug.sxy.infrastructure.minio;

import io.minio.*;
import io.minio.errors.*;
import io.minio.http.Method;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.TimeUnit;

/**
 * @version 1.0
 * @Date 2025/8/4 19:46
 * @Description MinIO文件存储服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class MinIOService implements IMinIOService {

    private final MinioClient minioClient;

    public MinIOService(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    @Value("${minio.bucket-name:car-model-service}")
    private String bucketName;

    @Value("${minio.endpoint}")
    private String endpoint;

    @PostConstruct
    public void init() {
        log.info("MinIO文件存储服务初始化，bucket={}, endpoint={}", bucketName, endpoint);
    }

    @Override
    public void uploadFile(Path tempPath, String objectName, String contentType) {
        try {
            File file = tempPath.toFile();
            // 上传文件到MinIO
            try (InputStream inputStream = Files.newInputStream(tempPath)) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(bucketName)
                                .object(objectName)
                                .stream(inputStream, file.length(), -1)
                                .contentType(contentType)
                                .build()
                );
            }
            log.info("文件上传成功 objectName={}", objectName);
        } catch (Exception e) {
            log.error("上传文件失败", e);
            throw new RuntimeException("上传文件失败: " + e.getMessage(), e);
        }
    }

    @Override
    public void uploadFile(MultipartFile file, String objectName) {
        try {
            // 上传文件到MinIO
            try (InputStream inputStream = file.getInputStream()) {
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(bucketName)
                                .object(objectName)
                                .stream(inputStream, file.getSize(), -1)
                                .contentType(file.getContentType())
                                .build()
                );
            }
            log.info("文件上传成功 objectName={}", objectName);
        } catch (Exception e) {
            log.error("上传文件失败", e);
            throw new RuntimeException("上传文件失败: " + e.getMessage(), e);
        }
    }

    @Override
    public byte[] downloadFile(String objectName) throws IOException {
        try {
            log.info("从MinIO获取文件 bucket={}, objectName={}", bucketName, objectName);
            // 从MinIO获取文件
            InputStream inputStream = minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );
            // 读取输入流到字节数组
            byte[] data = inputStream.readAllBytes();
            inputStream.close();
            log.info("成功从MinIO获取文件，文件大小: {} bytes", data.length);

            return data;
        } catch (MinioException e) {
            log.error("从MinIO获取文件失败", e);
            throw new IOException("获取文件失败: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("读取文件异常", e);
            throw new IOException("读取文件异常: " + e.getMessage(), e);
        }
    }


    @Override
    public boolean deleteFile(String objectName) {
        try {
            if (StringUtils.isBlank(objectName)) {
                return true;
            }
            log.info("开始删除文件，objectName: {}", objectName);
            // 删除MinIO中的文件
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );
            log.info("文件删除成功，objectName: {}", objectName);

            return true;
        } catch (Exception e) {
            log.error("文件删除失败 objectName={}", objectName, e);
            return false;
        }
    }

    @Override
    public String generatePresignedUrl(String path, int expiryDuration, TimeUnit timeUnit) {
        try {
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .bucket(bucketName)
                            .object(path)
                            .expiry(expiryDuration, timeUnit)
                            .method(Method.GET)
                            .build()
            );
        } catch (MinioException | IOException | NoSuchAlgorithmException | InvalidKeyException e) {
            return null;
        }
    }

    @Override
    public String getFileInfo(String objectName) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );

            return String.format("文件: %s, 大小: %d bytes, 最后修改: %s",
                    objectName,
                    stat.size(),
                    stat.lastModified());
        } catch (Exception e) {
            log.warn("获取文件信息失败", e);
            return "文件不存在或获取信息失败";
        }
    }

    @Override
    public boolean isExists(String objectName) {
        try {
            minioClient.statObject(
                    io.minio.StatObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .build()
            );
            return true;
        } catch (Exception e) {
            log.warn("文件不存在 bucket={}, objectName={}", bucketName, objectName);
            return false;
        }
    }


}
