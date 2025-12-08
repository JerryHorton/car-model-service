package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.workhour.adapter.repository.IWorkHourFormatRepository;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatExcelData;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatPage;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.infrastructure.dao.IWorkHourFormatDao;
import cn.cug.sxy.infrastructure.dao.converter.WorkHourFormatConverter;
import cn.cug.sxy.infrastructure.dao.po.WorkHourFormatPO;
import cn.cug.sxy.infrastructure.local.excel.ExcelUtils;
import cn.cug.sxy.infrastructure.local.excel.WorkHourFormatExcelRowParser;
import cn.cug.sxy.infrastructure.minio.IMinIOService;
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
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板仓储实现
 * @Author jerryhotton
 */

@Repository
public class WorkHourFormatRepository extends AbstractRepository implements IWorkHourFormatRepository {

    private final IWorkHourFormatDao workHourFormatDao;
    private final TransactionTemplate transactionTemplate;
    private final IMinIOService minioService;
    private final IRedisService redisService;

    public WorkHourFormatRepository(
            IWorkHourFormatDao workHourFormatDao,
            TransactionTemplate transactionTemplate,
            IMinIOService minioService,
            IRedisService redisService) {
        this.workHourFormatDao = workHourFormatDao;
        this.transactionTemplate = transactionTemplate;
        this.minioService = minioService;
        this.redisService = redisService;
    }

    @Override
    public WorkHourFormatEntity save(WorkHourFormatEntity workHourFormatEntity) {
        WorkHourFormatPO workHourFormatPO = WorkHourFormatConverter.toPO(workHourFormatEntity);
        transactionTemplate.execute(status -> {
            try {
                workHourFormatDao.insert(workHourFormatPO);
            } catch (Exception e) {
                status.setRollbackOnly();
                throw e;
            }
            return 1;
        });
        if (workHourFormatPO.getId() != null && workHourFormatEntity.getId() == null) {
            workHourFormatEntity.setId(new WorkHourFormatId(workHourFormatPO.getId()));
        }
        return workHourFormatEntity;
    }

    @Override
    public boolean update(WorkHourFormatEntity workHourFormatEntity) {
        WorkHourFormatPO workHourFormatPO = WorkHourFormatConverter.toPO(workHourFormatEntity);
        int rows = workHourFormatDao.update(workHourFormatPO);
        return rows > 0;
    }

    @Override
    public Optional<WorkHourFormatEntity> findById(WorkHourFormatId workHourFormatId) {
        WorkHourFormatPO workHourFormatPO = getDataFromCacheOrDB(
                Constants.RedisKey.WORK_HOUR_FORMAT_BY_ID_KEY + workHourFormatId.getId(),
                () -> workHourFormatDao.selectByIdAndEditor(workHourFormatId.getId(), null)
        );
        return Optional.ofNullable(workHourFormatPO).map(WorkHourFormatConverter::toEntity);
    }

    @Override
    public WorkHourFormatEntity findByCode(String code) {
        List<WorkHourFormatPO> list = workHourFormatDao.selectByCondition(null, null, code, null);
        if (list == null || list.isEmpty()) {
            return null;
        }
        return WorkHourFormatConverter.toEntity(list.get(0));
    }

    @Override
    public boolean existsByCode(String code) {
        return workHourFormatDao.existsByCode(code);
    }

    @Override
    public WorkHourFormatPage queryPage(String description, String codeKeyword, String type, Status status, Integer pageNo, Integer pageSize) {
        PageHelper.startPage(pageNo, pageSize);
        List<WorkHourFormatPO> workHourFormatPOList = getDataFromCacheOrDB(
                Constants.RedisKey.WORK_HOUR_FORMAT_PAGE_KEY + pageNo + Constants.UNDERLINE + pageSize,
                () -> workHourFormatDao.selectByCondition(
                        description,
                        status != null ? status.getCode() : null,
                        codeKeyword,
                        type
                )
        );
        PageInfo<WorkHourFormatPO> pageInfo = new PageInfo<>(workHourFormatPOList);
        List<WorkHourFormatEntity> records = pageInfo.getList().stream()
                .map(WorkHourFormatConverter::toEntity)
                .collect(Collectors.toList());

        return WorkHourFormatPage.builder()
                .records(records)
                .total(pageInfo.getTotal())
                .pageNo(pageNo)
                .pageSize(pageSize)
                .build();
    }

    @Override
    public List<WorkHourFormatEntity> queryList(String description, String codeKeyword, String type, Status status) {
        List<WorkHourFormatPO> list = workHourFormatDao.selectByCondition(
                description,
                status != null ? status.getCode() : null,
                codeKeyword,
                type
        );
        return list.stream()
                .map(WorkHourFormatConverter::toEntity)
                .collect(Collectors.toList());
    }

    @Override
    public boolean deleteById(WorkHourFormatId workHourFormatId) {
        int rows = workHourFormatDao.deleteById(workHourFormatId.getId());
        return rows > 0;
    }

    @Override
    public void uploadTemplate(MultipartFile file) {
        String objectName = TemplateFileType.WORK_HOUR_FORMAT_TEMPLATE.generateTemplatePath();
        minioService.uploadFile(file, objectName);
    }

    @Override
    public List<WorkHourFormatExcelData> readWorkHourFormatExcel(MultipartFile file) throws IOException {
        return ExcelUtils.readExcel(file, new WorkHourFormatExcelRowParser());
    }

    @Override
    public byte[] getWorkHourFormatTemplate() {
        String objectName = TemplateFileType.WORK_HOUR_FORMAT_TEMPLATE.generateTemplatePath();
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
    public String validateWorkHourFormatExcelData(WorkHourFormatExcelData excelData) {
        // 校验工时代码
        if (excelData.getCode() == null || excelData.getCode().trim().isEmpty()) {
            return "工时代码不能为空";
        }
        // 校验工时类型
        if (excelData.getType() == null || excelData.getType().trim().isEmpty()) {
            return "工时类型不能为空";
        }
        if (!WorkHourType.MAIN.getCode().equals(excelData.getType()) && !WorkHourType.SUB.getCode().equals(excelData.getType())) {
            return "工时类型无效，必须是 " + WorkHourType.MAIN.getCode() + " 或 " + WorkHourType.SUB.getCode();
        }

        return null;
    }

    @Override
    public boolean occupyAtomic(WorkHourFormatId workHourFormatId, String editor) {
        String lockKey = Constants.RedisKey.EDIT_WORK_HOUR_FORMAT_LOCK_KEY + workHourFormatId.getId();
        RLock lock = redisService.getLock(lockKey);
        try {
            // 尝试获取锁，超时时间为3秒
            boolean isLocked = lock.tryLock(3, 3, TimeUnit.SECONDS);
            if (isLocked) {
                WorkHourFormatEntity workHourFormatEntity = findById(workHourFormatId).orElse(null);
                if (workHourFormatEntity == null || (Status.EDITING.equals(workHourFormatEntity.getEditStatus()) && !editor.equals(workHourFormatEntity.getCurrentEditor()))) {
                    return false;
                }
                // 未被占用
                return editor.equals(workHourFormatEntity.getCurrentEditor()) || updateCurrentEditor(workHourFormatEntity, editor) != 0;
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
    public int removeEditor(WorkHourFormatId workHourFormatId, String editor) {
        return workHourFormatDao.removeEditor(workHourFormatId.getId(), editor);
    }

    private int updateCurrentEditor(WorkHourFormatEntity workHourFormatEntity, String editor) {
        return workHourFormatDao.updateCurrentEditor(workHourFormatEntity.getId().getId(), editor);
    }

}

