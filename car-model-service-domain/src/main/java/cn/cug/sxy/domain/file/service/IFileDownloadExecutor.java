package cn.cug.sxy.domain.file.service;

import java.io.IOException;

/**
 * @version 1.0
 * @Date 2025/9/30 17:25
 * @Description 文件下载执行器接口
 * @Author jerryhotton
 */

public interface IFileDownloadExecutor {

    /**
     * 下载文件
     *
     * @param filePath 文件路径
     * @return 文件字节数组
     */
    byte[] downloadFile(String filePath) throws IOException;

}

