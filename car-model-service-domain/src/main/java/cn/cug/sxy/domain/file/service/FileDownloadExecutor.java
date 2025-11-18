package cn.cug.sxy.domain.file.service;

import cn.cug.sxy.domain.file.adapter.repository.IFileUploadRepository;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * @version 1.0
 * @Date 2025/9/30 17:25
 * @Description 文件下载执行器实现类
 * @Author jerryhotton
 */

@Service
public class FileDownloadExecutor implements IFileDownloadExecutor {

    private final IFileUploadRepository fileUploadRepository;

    public FileDownloadExecutor(IFileUploadRepository fileUploadRepository) {
        this.fileUploadRepository = fileUploadRepository;
    }

    @Override
    public byte[] downloadFile(String filePath) throws IOException {
        return fileUploadRepository.downloadFile(filePath);
    }

}
