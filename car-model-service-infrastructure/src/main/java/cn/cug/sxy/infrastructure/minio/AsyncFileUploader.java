package cn.cug.sxy.infrastructure.minio;

import cn.cug.sxy.domain.file.model.entity.FileUploadTaskEntity;
import cn.cug.sxy.domain.file.service.IFileUploadManager;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.*;
import java.util.function.Consumer;

/**
 * @version 1.0
 * @Date 2025/9/28 17:23
 * @Description 异步文件上传器
 * @Author jerryhotton
 */

@Component
public class AsyncFileUploader {

    private final IFileUploadManager fileUploadManager;

    public AsyncFileUploader(IFileUploadManager fileUploadManager) {
        this.fileUploadManager = fileUploadManager;
    }

    @FunctionalInterface
    public interface ThrowingUpload {
        void upload(Path localTempPath) throws Exception;
    }

    private static final ExecutorService EXECUTOR;

    static {
        // 有界线程池，简单可靠
        BlockingQueue<Runnable> queue = new LinkedBlockingQueue<>(512);
        EXECUTOR = new ThreadPoolExecutor(
                Math.max(2, Runtime.getRuntime().availableProcessors() / 2),
                Math.max(4, Runtime.getRuntime().availableProcessors() * 2),
                60L, TimeUnit.SECONDS,
                queue,
                new CustomizableThreadFactory("async-upload-"),
                new ThreadPoolExecutor.CallerRunsPolicy()
        );
    }

    /**
     * 暂存并异步上传。
     *
     * @param file      来自请求的文件
     * @param uploader  真正执行上传的函数（例如调用 MinIO/S3 putObject），只拿到本地临时路径
     * @param onSuccess 成功回调（可为 null）
     * @param onFailure 失败回调（可为 null）
     * @throws IOException 暂存失败
     */
    public void stageAndUploadAsync(MultipartFile file,
                                    String bizId,
                                    ThrowingUpload uploader,
                                    Runnable onSuccess,
                                    Consumer<Exception> onFailure) throws IOException {
        String prefix = FileUploadUtil.getFileNameWithoutExtension(file.getOriginalFilename());
        String suffix = FileUploadUtil.getFileExtension(file.getOriginalFilename());
        Path tempPath = Files.createTempFile(prefix, suffix);
        // 将请求内文件安全落地
        file.transferTo(tempPath);
        // 先在当前线程创建上传任务，避免在异步线程里阻塞导致难以排查
        FileUploadTaskEntity fileUploadTaskEntity = FileUploadTaskEntity.create(bizId, file.getOriginalFilename());
        try {
            fileUploadTaskEntity = fileUploadManager.createUploadTask(fileUploadTaskEntity);
        } catch (Exception e) {
            // 创建任务失败则清理临时文件并抛出，避免资源泄漏
            safeDelete(tempPath);
            throw e;
        }
        // 提交异步上传任务（只做上传和状态更新，减少阻塞点）
        FileUploadTaskEntity finalFileUploadTaskEntity = fileUploadTaskEntity;
        EXECUTOR.submit(() -> {
            try {
                uploader.upload(tempPath);
                if (onSuccess != null) {
                    // 成功后执行回调
                    onSuccess.run();
                }
                // 更新上传任务状态为成功
                finalFileUploadTaskEntity.uploadSuccess();
                fileUploadManager.updateUploadTask(finalFileUploadTaskEntity);
            } catch (Exception e) {
                if (onFailure != null) {
                    // 失败后执行回调
                    onFailure.accept(e);
                }
                // 更新上传任务状态为失败
                finalFileUploadTaskEntity.uploadFailed();
                try {
                    fileUploadManager.updateUploadTask(finalFileUploadTaskEntity);
                } catch (Exception ignore) {
                }
            } finally {
                // 无论成功或失败，都删除临时文件
                safeDelete(tempPath);
            }
        });
    }

    private static void safeDelete(Path p) {
        try {
            Files.deleteIfExists(p);
        } catch (Exception ignore) {
        }
    }

}