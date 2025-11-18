package cn.cug.sxy.api;

import org.springframework.http.ResponseEntity;

/**
 * @version 1.0
 * @Date 2025/9/30 17:19
 * @Description 文件下载服务接口
 * @Author jerryhotton
 */

public interface IFileDownloadService {

    /**
     * 下载文件
     *
     * @param objectName 文件对象名
     * @return 文件字节数组
     */
    ResponseEntity<byte[]> downloadFile(String objectName);

}
