package cn.cug.sxy.domain.file.service;

import cn.cug.sxy.domain.file.adapter.repository.IFileUploadRepository;
import cn.cug.sxy.domain.file.model.entity.FileUploadTaskEntity;
import cn.cug.sxy.domain.file.model.valobj.FileUploadStatus;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/9/30 09:19
 * @Description 文件上传管理服务实现类
 * @Author jerryhotton
 */

@Service
public class FileUploadManager implements IFileUploadManager {

    private final IFileUploadRepository fileUploadRepository;

    public FileUploadManager(IFileUploadRepository fileUploadRepository) {
        this.fileUploadRepository = fileUploadRepository;
    }

    @Override
    public FileUploadTaskEntity createUploadTask(FileUploadTaskEntity fileUploadTaskEntity) {
        return fileUploadRepository.save(fileUploadTaskEntity);
    }

    @Override
    public int updateUploadTask(FileUploadTaskEntity fileUploadTaskEntity) {
        return fileUploadRepository.update(fileUploadTaskEntity);
    }

    @Override
    public FileUploadStatus getUploadTaskStatus(String bizId) {
        FileUploadTaskEntity fileUploadTaskEntity = fileUploadRepository.findUploadTaskByBizId(bizId);
        if (fileUploadTaskEntity == null) {
            return FileUploadStatus.UPLOADING;
        }

        return fileUploadTaskEntity.getStatus();
    }

}
