package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.file.adapter.repository.IFileUploadRepository;
import cn.cug.sxy.domain.file.model.entity.FileUploadTaskEntity;
import cn.cug.sxy.infrastructure.dao.IFileUploadTaskDao;
import cn.cug.sxy.infrastructure.dao.converter.FileUploadTaskConverter;
import cn.cug.sxy.infrastructure.dao.po.FileUploadTaskPO;
import cn.cug.sxy.infrastructure.minio.IMinIOService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.io.IOException;

/**
 * @version 1.0
 * @Date 2025/9/29 19:28
 * @Description 文件上传任务仓储实现类
 * @Author jerryhotton
 */

@Slf4j
@Repository
public class FileUploadRepository implements IFileUploadRepository {

    private final IFileUploadTaskDao fileUploadTaskDao;
    private final IMinIOService minIOService;

    public FileUploadRepository(
            IFileUploadTaskDao fileUploadTaskDao,
            IMinIOService minIOService) {
        this.fileUploadTaskDao = fileUploadTaskDao;
        this.minIOService = minIOService;
    }

    @Override
    public FileUploadTaskEntity save(FileUploadTaskEntity fileUploadTaskEntity) {
        log.info("save fileUploadTaskEntity:{}", fileUploadTaskEntity);
        FileUploadTaskPO po = FileUploadTaskConverter.toPO(fileUploadTaskEntity);
        fileUploadTaskDao.insert(po);
        fileUploadTaskEntity.setId(po.getId());

        return fileUploadTaskEntity;
    }

    @Override
    public int update(FileUploadTaskEntity fileUploadTaskEntity) {
        FileUploadTaskPO po = FileUploadTaskConverter.toPO(fileUploadTaskEntity);
        return fileUploadTaskDao.update(po);
    }

    @Override
    public FileUploadTaskEntity findUploadTaskByBizId(String bizId) {
        return FileUploadTaskConverter.toEntity(fileUploadTaskDao.selectByBizId(bizId));
    }

    @Override
    public byte[] downloadFile(String filePath) throws IOException {
        return minIOService.downloadFile(filePath);
    }

}
