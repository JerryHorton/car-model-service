package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IFileDownloadService;
import cn.cug.sxy.domain.file.service.IFileDownloadExecutor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

/**
 * @version 1.0
 * @Date 2025/9/30 17:20
 * @Description 文件下载服务
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/file/")
public class FileDownloadService implements IFileDownloadService {

    private final IFileDownloadExecutor fileDownloadExecutor;

    public FileDownloadService(IFileDownloadExecutor fileDownloadExecutor) {
        this.fileDownloadExecutor = fileDownloadExecutor;
    }

    @RequestMapping(value = "download", method = RequestMethod.GET)
    @Override
    public ResponseEntity<byte[]> downloadFile(String filePath) {
        try {
            log.info("下载文件 filePath={}", filePath);
            byte[] fileBytes = fileDownloadExecutor.downloadFile(filePath);
            log.info("下载文件成功 filePath={}, 文件大小={} bytes", filePath, fileBytes.length);
            // 根据文件扩展名确定 Content-Type
            MediaType mediaType = determineMediaType(filePath);

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .body(fileBytes);
        } catch (Exception e) {
            log.error("下载文件异常 filePath={}", filePath, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 根据文件路径确定媒体类型
     */
    private MediaType determineMediaType(String filePath) {
        if (filePath == null || filePath.isEmpty()) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }

        String lowerPath = filePath.toLowerCase();

        // 图片类型
        if (lowerPath.endsWith(".jpg") || lowerPath.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        } else if (lowerPath.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        } else if (lowerPath.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        } else if (lowerPath.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        } else if (lowerPath.endsWith(".svg")) {
            return MediaType.parseMediaType("image/svg+xml");
        } else if (lowerPath.endsWith(".bmp")) {
            return MediaType.parseMediaType("image/bmp");
        } else if (lowerPath.endsWith(".ico")) {
            return MediaType.parseMediaType("image/x-icon");
        }
        // PDF文档
        else if (lowerPath.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        }
        // Excel文件
        else if (lowerPath.endsWith(".xlsx")) {
            return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        } else if (lowerPath.endsWith(".xls")) {
            return MediaType.parseMediaType("application/vnd.ms-excel");
        }
        // Word文档
        else if (lowerPath.endsWith(".docx")) {
            return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        } else if (lowerPath.endsWith(".doc")) {
            return MediaType.parseMediaType("application/msword");
        }
        // 文本文件
        else if (lowerPath.endsWith(".txt")) {
            return MediaType.TEXT_PLAIN;
        } else if (lowerPath.endsWith(".json")) {
            return MediaType.APPLICATION_JSON;
        } else if (lowerPath.endsWith(".xml")) {
            return MediaType.APPLICATION_XML;
        } else if (lowerPath.endsWith(".csv")) {
            return MediaType.parseMediaType("text/csv");
        }
        // 压缩文件
        else if (lowerPath.endsWith(".zip")) {
            return MediaType.parseMediaType("application/zip");
        } else if (lowerPath.endsWith(".rar")) {
            return MediaType.parseMediaType("application/x-rar-compressed");
        }
        // 默认
        else {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

}
