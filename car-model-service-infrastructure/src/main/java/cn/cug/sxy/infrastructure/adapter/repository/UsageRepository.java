package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.usage.adapter.repository.IUsageRepository;
import cn.cug.sxy.domain.usage.model.entity.UsageEntity;
import cn.cug.sxy.domain.usage.model.valobj.UsageId;
import cn.cug.sxy.infrastructure.dao.converter.UsageConverter;
import cn.cug.sxy.infrastructure.dao.IUsageDao;
import cn.cug.sxy.infrastructure.dao.po.UsagePO;
import cn.cug.sxy.infrastructure.minio.AsyncFileUploader;
import cn.cug.sxy.infrastructure.minio.FileUploadUtil;
import cn.cug.sxy.infrastructure.minio.IMinIOService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Repository;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/8/6 10:53
 * @Description 用法仓储实现
 * @Author jerryhotton
 */

@Slf4j
@Repository
public class UsageRepository implements IUsageRepository {

    private final IUsageDao usageDao;
    private final AsyncFileUploader asyncFileUploader;
    private final IMinIOService minIOService;

    public UsageRepository(
            IUsageDao usageDao,
            AsyncFileUploader asyncFileUploader,
            IMinIOService minIOService) {
        this.usageDao = usageDao;
        this.asyncFileUploader = asyncFileUploader;
        this.minIOService = minIOService;
    }

    @Override
    public UsageEntity save(UsageEntity usage, MultipartFile explodedViewFile) {
        // 保存用法
        UsagePO usagePO = UsageConverter.toPO(usage);
        usageDao.insert(usagePO);
        if (usagePO.getId() != null) {
            usage.setId(new UsageId(usagePO.getId()));
        }
        // 处理文件上传
        if (explodedViewFile != null && !explodedViewFile.isEmpty()) {
            // 异步上传爆炸图
            uploadExplodedViewImage(explodedViewFile, usage);
        }

        return usage;
    }

    @Override
    public UsageEntity update(UsageEntity usage, MultipartFile explodedViewFile) {
        // 更新用法
        UsagePO usagePO = UsageConverter.toPO(usage);
        usageDao.update(usagePO);
        if (explodedViewFile != null && !explodedViewFile.isEmpty()) {
            // 异步处理文件更新
            uploadExplodedViewImage(explodedViewFile, usage);
        }

        return usage;
    }

    @Override
    public Optional<UsageEntity> findById(UsageId usageId) {
        if (usageId == null || usageId.getId() == null) {
            return Optional.empty();
        }
        UsagePO usagePO = usageDao.selectById(usageId.getId());
        if (usagePO == null) {
            return Optional.empty();
        }
        UsageEntity entity = UsageConverter.toEntity(usagePO);

        return Optional.of(entity);
    }

    @Override
    public List<UsageEntity> findByIds(List<UsageId> usageIds) {
        if (usageIds == null || usageIds.isEmpty()) {
            return Collections.emptyList();
        }
        List<UsagePO> usagePOS = usageDao.selectByIds(usageIds.stream().map(UsageId::getId).collect(Collectors.toList()));
        if (usagePOS == null || usagePOS.isEmpty()) {
            return Collections.emptyList();
        }

        return UsageConverter.toEntityList(usagePOS);
    }

    @Override
    public List<UsageEntity> findByNameLike(String nameKeyword) {
        if (StringUtils.isNotBlank(nameKeyword)) {
            nameKeyword = nameKeyword.trim().replace("%", "\\%").replace("_", "\\_");
        }
        String likePattern = "%" + nameKeyword + "%";
        List<UsagePO> usagePOs = usageDao.selectByNameLike(likePattern);
        if (usagePOs == null || usagePOs.isEmpty()) {
            return Collections.emptyList();
        }

        return UsageConverter.toEntityList(usagePOs);
    }

    @Override
    public List<UsageEntity> findAllEnabled() {
        List<UsagePO> usagePOs = usageDao.selectAllEnabled();
        if (usagePOs == null || usagePOs.isEmpty()) {
            return Collections.emptyList();
        }

        return UsageConverter.toEntityList(usagePOs);
    }

    @Override
    public boolean deleteById(UsageId usageId) {
        if (usageId == null) {
            return false;
        }

        return usageDao.deleteById(usageId.getId()) > 0;
    }

    @Override
    public int updateStatus(UsageEntity usage) {
        // 更新用法状态
        return usageDao.updateStatus(usage.getId().getId(), usage.getStatus().name());
    }

    private void uploadExplodedViewImage(MultipartFile file, UsageEntity usageEntity) {
        // 异步上传爆炸图
        try {
            asyncFileUploader.stageAndUploadAsync(
                    file,
                    usageEntity.getBizId(),
                    (tempPath) -> {
                        String objectName = generateExplodedViewPath(usageEntity.getId().getId(), file.getOriginalFilename());
                        minIOService.uploadFile(tempPath, objectName, file.getContentType());
                        usageEntity.setExplodedViewImg(objectName);
                    },
                    () -> usageDao.updateExplodedViewImg(usageEntity.getId().getId(), usageEntity.getExplodedViewImg()),
                    (e) -> log.error("上传爆炸图失败, usageId: {}", usageEntity.getId().getId(), e)
            );
        } catch (IOException ignored) {

        }
    }

    private String generateExplodedViewPath(Long usageId, String fileName) {
        // 生成路径格式: exploded-views/usage_{usageId}/yyyyMMdd/uuid_originalName
        String datePath = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String extension = FileUploadUtil.getFileExtension(fileName);
        String newFileName = uuid + extension;

        return String.format("exploded-views/usage_%d/%s/%s",
                usageId, datePath, newFileName);
    }

}
