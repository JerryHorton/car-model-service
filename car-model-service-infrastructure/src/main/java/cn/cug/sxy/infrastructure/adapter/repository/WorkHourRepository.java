package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.part.model.valobj.PartId;
import cn.cug.sxy.domain.workhour.adapter.repository.IWorkHourRepository;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.*;
import cn.cug.sxy.infrastructure.dao.converter.WorkHourConverter;
import cn.cug.sxy.infrastructure.dao.IPartHourDao;
import cn.cug.sxy.infrastructure.dao.IWorkHourDao;
import cn.cug.sxy.infrastructure.dao.po.PartHourPO;
import cn.cug.sxy.infrastructure.dao.po.WorkHourPO;
import cn.cug.sxy.infrastructure.local.excel.WorkHourDataValidator;
import cn.cug.sxy.infrastructure.local.excel.WorkHourExcelRowParser;
import cn.cug.sxy.infrastructure.minio.IMinIOService;
import cn.cug.sxy.infrastructure.local.excel.ExcelUtils;
import cn.cug.sxy.infrastructure.redis.IRedisService;
import cn.cug.sxy.types.common.Constants;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.enums.TemplateFileType;
import cn.cug.sxy.types.exception.AppException;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.redisson.api.RLock;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时仓储实现
 * @Author jerryhotton
 */

@Repository
public class WorkHourRepository implements IWorkHourRepository {

    private final IWorkHourDao workHourDao;
    private final IPartHourDao partHourDao;
    private final IMinIOService minioService;
    private final IRedisService redisService;
    private final TransactionTemplate transactionTemplate;

    public WorkHourRepository(
            IWorkHourDao workHourDao,
            IPartHourDao partHourDao,
            IMinIOService minioService,
            IRedisService redisService,
            TransactionTemplate transactionTemplate) {
        this.workHourDao = workHourDao;
        this.partHourDao = partHourDao;
        this.minioService = minioService;
        this.redisService = redisService;
        this.transactionTemplate = transactionTemplate;
    }

    @Override
    public WorkHourEntity save(WorkHourEntity workHourEntity) {
        WorkHourPO workHourPO = WorkHourConverter.toPO(workHourEntity);
        transactionTemplate.execute(status -> {
            try {
                workHourDao.insert(workHourPO);
                // 新增子工时需要更新主工时的标准工时
                if (workHourEntity.isSubWorkHour()) {
                    WorkHourPO parentWorkHourPO = workHourDao.selectById(workHourEntity.getParentId().getId());
                    if (parentWorkHourPO == null) {
                        throw new AppException(ResponseCode.PARENT_WORK_HOUR_NOT_FOUND_ERROR);
                    }
                    parentWorkHourPO.setStandardHours(parentWorkHourPO.getStandardHours().add(workHourEntity.getStandardHours()));
                    workHourDao.update(parentWorkHourPO);
                }
            } catch (Exception e) {
                status.setRollbackOnly();
                throw e;
            }
            return 1;
        });
        // 设置生成的ID
        if (workHourPO.getId() != null && workHourEntity.getId() == null) {
            workHourEntity.setId(new WorkHourId(workHourPO.getId()));
        }

        return workHourEntity;
    }

    @Override
    public WorkHourEntity saveWithoutUpdatingParent(WorkHourEntity workHourEntity) {
        WorkHourPO workHourPO = WorkHourConverter.toPO(workHourEntity);
        transactionTemplate.execute(status -> {
            try {
                workHourDao.insert(workHourPO);
                // 不更新父工时的标准工时，用于批量创建场景
            } catch (Exception e) {
                status.setRollbackOnly();
                throw e;
            }
            return 1;
        });
        // 设置生成的ID
        if (workHourPO.getId() != null && workHourEntity.getId() == null) {
            workHourEntity.setId(new WorkHourId(workHourPO.getId()));
        }

        return workHourEntity;
    }

    @Override
    public Optional<WorkHourEntity> findById(WorkHourId workHourId) {
        if (workHourId == null) {
            return Optional.empty();
        }
        WorkHourPO workHourPO = workHourDao.selectById(workHourId.getId());
        if (workHourPO == null) {
            return Optional.empty();
        }

        return Optional.of(WorkHourConverter.toEntity(workHourPO));
    }

    @Override
    public Optional<WorkHourEntity> findByCode(WorkHourCode workHourCode) {
        if (workHourCode == null) {
            return Optional.empty();
        }
        WorkHourPO workHourPO = workHourDao.selectByCode(workHourCode.getCode());
        if (workHourPO == null) {
            return Optional.empty();
        }

        return Optional.of(WorkHourConverter.toEntity(workHourPO));
    }

    @Override
    public List<WorkHourEntity> findByParentId(WorkHourId parentId) {
        if (parentId == null) {
            return List.of();
        }
        List<WorkHourPO> workHourPOList = workHourDao.selectByParentId(parentId.getId());

        return workHourPOList.stream()
                .map(WorkHourConverter::toEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<WorkHourEntity> findAllMainWorkHours() {
        List<WorkHourPO> workHourPOList = workHourDao.selectAllMainWorkHours();

        return workHourPOList.stream()
                .map(WorkHourConverter::toEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<WorkHourEntity> findByStatus(Status status) {
        if (status == null) {
            return List.of();
        }
        List<WorkHourPO> workHourPOList = workHourDao.selectByStatus(status.getCode());

        return workHourPOList.stream()
                .map(WorkHourConverter::toEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<WorkHourEntity> findByType(WorkHourType type) {
        if (type == null) {
            return List.of();
        }
        List<WorkHourPO> workHourPOList = workHourDao.selectByType(type.getCode());

        return WorkHourConverter.toEntityList(workHourPOList);
    }

    @Override
    public boolean existsByCode(WorkHourCode workHourCode) {
        if (workHourCode == null) {
            return false;
        }

        return workHourDao.existsByCode(workHourCode.getCode());
    }

    @Override
    public boolean remove(WorkHourId workHourId) {
        if (workHourId == null) {
            return false;
        }
        int count = workHourDao.deleteById(workHourId.getId());

        return count == 1;
    }

    @Override
    public int update(WorkHourEntity workHourEntity) {
        if (workHourEntity == null) {
            return 0;
        }
        WorkHourPO workHourPO = WorkHourConverter.toPO(workHourEntity);

        return workHourDao.update(workHourPO);
    }

    @Override
    public void uploadTemplate(MultipartFile file) {
        String objectName = TemplateFileType.WORK_HOUR.generateTemplatePath();
        minioService.uploadFile(file, objectName);
    }

    @Override
    public List<WorkHourExcelData> readWorkHourExcel(MultipartFile file) throws IOException {
        return ExcelUtils.readExcel(file, new WorkHourExcelRowParser());
    }

    @Override
    public byte[] getWorkHourTemplate() {
        String objectName = TemplateFileType.WORK_HOUR.generateTemplatePath();
        boolean exists = minioService.isExists(objectName);
        if (!exists) {
            throw new AppException(ResponseCode.TEMPLATE_NOT_FOUND);
        }
        try {
            return minioService.downloadFile(objectName);
        } catch (IOException e) {
            throw new AppException(ResponseCode.TEMPLATE_READ_ERROR, e);
        }
    }

    @Override
    public String validateWorkHourExcelData(WorkHourExcelData excelData) {
        // 校验工时Excel数据
        return WorkHourDataValidator.validateWorkHourData(excelData);
    }

    @Override
    public int removeEditor(WorkHourId workHourId, String editor) {
        Optional<WorkHourEntity> workHourEntityOpt = findById(workHourId);
        if (workHourEntityOpt.isEmpty()) {
            return 0;
        }
        WorkHourEntity workHourEntity = workHourEntityOpt.get();
        if (workHourEntity.isMainWorkHour()) {
            return removeEditorByParentId(workHourEntity.getId(), editor);
        } else {
            return removeEditorByParentId(workHourEntity.getParentId(), editor);
        }
    }

    @Override
    public List<WorkHourEntity> findMainByPartId(PartId partId) {
        List<PartHourPO> partHourPOS = partHourDao.selectByPartId(partId.getId());

        return partHourPOS.stream()
                .map(partHourPO -> findById(new WorkHourId(partHourPO.getHourId())).orElse(null))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    @Override
    public int updateCurrentEditor(WorkHourEntity workHourEntity, String editor) {
        if (workHourEntity.isMainWorkHour()) {
            return updateCurrentEditorByParentId(workHourEntity.getId(), editor);
        } else {
            return updateCurrentEditorByParentId(workHourEntity.getParentId(), editor);
        }
    }

    @Override
    public boolean occupyAtomic(WorkHourId workHourId, String editor) {
        WorkHourEntity workHourEntity = findById(workHourId).orElse(null);
        if (workHourEntity == null) {
            return false;
        }
        WorkHourId parentId = workHourEntity.getParentId();
        String lockKey = Constants.RedisKey.EDIT_WORK_HOUR_LOCK_KEY + parentId.getId();
        RLock lock = redisService.getLock(lockKey);
        try {
            // 尝试获取锁，超时时间为3秒
            boolean isLocked = lock.tryLock(3, 3, TimeUnit.SECONDS);
            if (isLocked) {
                if ("EDITING".equals(workHourEntity.getEditStatus()) && !editor.equals(workHourEntity.getCurrentEditor())) {
                    return false;
                }
                // 已被本人占或未被占用
                return editor.equals(workHourEntity.getCurrentEditor()) || updateCurrentEditor(workHourEntity, editor) != 0;
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (lock.isLocked() && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }

        return false;
    }

    @Override
    public WorkHourPage findMainWorkHoursByCondition(Long usageId, String codeKeyword, Status status, int pageNo, int pageSize) {
        // 开启分页
        PageHelper.startPage(pageNo, pageSize);
        // 执行查询
        if (codeKeyword != null) {
            codeKeyword = codeKeyword.replace("%", "\\%").replace("_", "\\_");
            codeKeyword = "%" + codeKeyword + "%";
        }
        List<WorkHourPO> workHourPOList = workHourDao.selectMainWorkHoursByCondition(usageId, status != null ? status.getCode() : null, codeKeyword);
        PageInfo<WorkHourPO> pageInfo = new PageInfo<>(workHourPOList);
        // 转换为实体列表
        List<WorkHourEntity> workHourEntityList = WorkHourConverter.toEntityList(workHourPOList);
        // 构建分页结果
        return WorkHourPage.builder()
                .workHours(workHourEntityList)
                .total(pageInfo.getTotal())
                .totalPages(pageInfo.getPages())
                .currentPage(pageInfo.getPageNum())
                .build();
    }

    @Override
    public WorkHourId findMainId(WorkHourId workHourId) {
        Optional<WorkHourEntity> workHourEntityOpt = findById(workHourId);
        if (workHourEntityOpt.isEmpty()) {
            return null;
        }
        WorkHourEntity workHourEntity = workHourEntityOpt.get();

        return workHourEntity.getId();
    }

    /**
     * 更新父工时及其子工时的当前编辑人
     *
     * @param parentId 父工时ID
     * @param editor   编辑人
     * @return 更新影响的行数
     */
    private int updateCurrentEditorByParentId(WorkHourId parentId, String editor) {
        AtomicInteger updated = new AtomicInteger();
        transactionTemplate.execute(status -> {
            List<WorkHourEntity> subWorkHours = findByParentId(parentId);
            for (WorkHourEntity subWorkHour : subWorkHours) {
                updated.addAndGet(workHourDao.updateCurrentEditor(subWorkHour.getId().getId(), editor));
            }
            updated.addAndGet(workHourDao.updateCurrentEditor(parentId.getId(), editor));
            if (updated.get() != subWorkHours.size() + 1) {
                status.setRollbackOnly();
                updated.set(0);
            }
            return 1;
        });

        return updated.get();
    }

    /**
     * 删除父工时及其子工时的当前编辑人
     *
     * @param parentId 父工时ID
     * @param editor   编辑人
     * @return 更新影响的行数
     */
    private int removeEditorByParentId(WorkHourId parentId, String editor) {
        AtomicInteger removed = new AtomicInteger();
        transactionTemplate.execute(status -> {
            try {
                List<WorkHourEntity> subWorkHours = findByParentId(parentId);
                for (WorkHourEntity subWorkHour : subWorkHours) {
                    removed.addAndGet(workHourDao.removeEditor(subWorkHour.getId().getId(), editor));
                }
                removed.addAndGet(workHourDao.removeEditor(parentId.getId(), editor));
                if (removed.get() != subWorkHours.size() + 1) {
                    status.setRollbackOnly();
                    removed.set(0);
                }
                return 1;
            } catch (Exception e) {
                status.setRollbackOnly();
                throw new RuntimeException("释放工时及其子工时的编辑锁失败", e);
            }
        });

        return removed.get();
    }

}