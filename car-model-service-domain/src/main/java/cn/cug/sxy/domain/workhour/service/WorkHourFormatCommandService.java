package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.workhour.adapter.repository.IWorkHourFormatRepository;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatExcelData;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板命令服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class WorkHourFormatCommandService implements IWorkHourFormatCommandService {

    private final IWorkHourFormatRepository workHourFormatRepository;
    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    @Resource
    @Lazy
    private WorkHourFormatCommandService self;

    public WorkHourFormatCommandService(
            IWorkHourFormatRepository workHourFormatRepository,
            IEditDraftService editDraftService,
            ObjectMapper objectMapper) {
        this.workHourFormatRepository = workHourFormatRepository;
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    @Override
    public WorkHourFormatEntity createWorkHourFormat(WorkHourFormatEntity workHourFormatEntity) {
        log.info("创建工时模板 code={}", workHourFormatEntity.getCode().getCode());

        // 检查代码是否已存在
        if (workHourFormatRepository.existsByCode(workHourFormatEntity.getCode().getCode())) {
            log.error("工时模板代码已存在 code={}", workHourFormatEntity.getCode().getCode());
            throw new AppException(ResponseCode.WORK_HOUR_CODE_EXISTS_ERROR);
        }

        return workHourFormatRepository.save(workHourFormatEntity);
    }

    @Override
    public WorkHourFormatEntity createWorkHourFormatDraft(WorkHourFormatEntity workHourFormatEntity, Long sessionId, String scopeId) {
        log.info("创建工时模板草稿 code={}", workHourFormatEntity.getCode().getCode());
        // 检查代码是否已存在
        if (workHourFormatRepository.existsByCode(workHourFormatEntity.getCode().getCode())) {
            log.error("工时模板代码已存在 code={}", workHourFormatEntity.getCode().getCode());
            throw new AppException(ResponseCode.WORK_HOUR_CODE_EXISTS_ERROR);
        }

        return saveWorkHourFormatDraft(workHourFormatEntity, null, sessionId, scopeId, EditType.CREATE.name(), "创建工时模板");
    }

    @Override
    public WorkHourFormatEntity updateWorkHourFormat(
            WorkHourFormatId workHourFormatId,
            String code,
            String description,
            String type,
            Status status) {
        log.info("更新工时模板 id={}", workHourFormatId.getId());

        WorkHourFormatEntity workHourFormatEntity = validateWorkHourFormat(workHourFormatId);
        workHourFormatEntity.update(
                code,
                description,
                type != null ? WorkHourType.fromCode(type) : null,
                status
        );
        workHourFormatRepository.update(workHourFormatEntity);

        return workHourFormatEntity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkHourFormatEntity updateWorkHourFormatWithDraft(
            WorkHourFormatId workHourFormatId,
            String code,
            String description,
            String type,
            Status status,
            Long sessionId,
            String scopeId) {
        log.info("更新工时模板草稿 id={}", workHourFormatId.getId());
        String username = CurrentUserContext.username();
        WorkHourFormatEntity workHourFormatEntity = validateWorkHourFormat(workHourFormatId);
        try {
            // 记录原始内容
            String originContent = objectMapper.writeValueAsString(workHourFormatEntity);
            // 更新实体
            workHourFormatEntity.update(
                    code,
                    description,
                    type != null ? WorkHourType.fromCode(type) : null,
                    status
            );
            // 保存草稿
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.WORK_HOUR_FORMAT.name(),
                    username,
                    EditType.UPDATE.name(),
                    workHourFormatEntity.getId().getId(),
                    originContent,
                    objectMapper.writeValueAsString(workHourFormatEntity),
                    Status.ENABLED.name(),
                    "更新工时模板");
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        return workHourFormatEntity;
    }

    @Override
    public boolean enableWorkHourFormat(WorkHourFormatId workHourFormatId) {
        log.info("启用工时模板 id={}", workHourFormatId.getId());
        updateWorkHourFormat(workHourFormatId, null, null, null, Status.ENABLED);
        return true;
    }

    @Override
    public boolean enableWorkHourFormatWithDraft(WorkHourFormatId workHourFormatId) {
        log.info("启用工时模板草稿 id={}", workHourFormatId.getId());
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        self.updateWorkHourFormatWithDraft(workHourFormatId, null, null, null, Status.ENABLED, sessionId, scopeId);
        return true;
    }

    @Override
    public boolean disableWorkHourFormat(WorkHourFormatId workHourFormatId) {
        log.info("禁用工时模板 id={}", workHourFormatId.getId());
        updateWorkHourFormat(workHourFormatId, null, null, null, Status.DISABLED);
        return true;
    }

    @Override
    public boolean disableWorkHourFormatWithDraft(WorkHourFormatId workHourFormatId) {
        log.info("禁用工时模板草稿 id={}", workHourFormatId.getId());
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        self.updateWorkHourFormatWithDraft(workHourFormatId, null, null, null, Status.DISABLED, sessionId, scopeId);
        return true;
    }

    @Override
    public boolean deleteWorkHourFormat(WorkHourFormatId workHourFormatId) {
        log.info("删除工时模板 id={}", workHourFormatId.getId());

        WorkHourFormatEntity workHourFormatEntity = validateWorkHourFormat(workHourFormatId);
        workHourFormatEntity.delete();
        workHourFormatRepository.update(workHourFormatEntity);

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteWorkHourFormatWithDraft(WorkHourFormatId workHourFormatId) {
        log.info("删除工时模板草稿 id={}", workHourFormatId.getId());

        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        WorkHourFormatEntity workHourFormatEntity = validateWorkHourFormat(workHourFormatId);
        deleteWithDraft(workHourFormatEntity, sessionId, scopeId);

        return true;
    }

    @Override
    public List<WorkHourFormatBatchUploadResultEntity> batchUploadWorkHourFormatDraft(MultipartFile file, String creator) {
        log.info("批量上传工时模板草稿 fileName={}, creator={}", file.getOriginalFilename(), creator);
        try {
            // 初始化结果列表
            List<WorkHourFormatBatchUploadResultEntity> results = new ArrayList<>();
            // 工时模板列表
            List<WorkHourFormatEntity> workHourFormatEntities = new ArrayList<>();
            // 调用Repository解析Excel文件
            List<WorkHourFormatExcelData> excelDataList = workHourFormatRepository.readWorkHourFormatExcel(file);
            log.info("解析到 {} 条工时模板数据", excelDataList.size());
            // 批量处理数据
            for (int i = 0; i < excelDataList.size(); i++) {
                WorkHourFormatExcelData excelData = excelDataList.get(i);
                int rowNumber = i + 2; // Excel行号从2开始（第1行是表头）
                // 调用Repository验证数据
                String errorMessage = workHourFormatRepository.validateWorkHourFormatExcelData(excelData);
                if (errorMessage != null) {
                    results.add(WorkHourFormatBatchUploadResultEntity.builder()
                            .rowNumber(rowNumber)
                            .code(excelData.getCode())
                            .description(excelData.getDescription())
                            .type(excelData.getType())
                            .success(false)
                            .errorMessage(errorMessage)
                            .build());
                    continue;
                }
                // 检查代码是否已存在
                if (workHourFormatRepository.existsByCode(excelData.getCode())) {
                    results.add(WorkHourFormatBatchUploadResultEntity.builder()
                            .rowNumber(rowNumber)
                            .code(excelData.getCode())
                            .description(excelData.getDescription())
                            .type(excelData.getType())
                            .success(false)
                            .errorMessage("工时代码已存在")
                            .build());
                    continue;
                }
                // 创建工时模板实体
                WorkHourFormatEntity entity = WorkHourFormatEntity.create(
                        new WorkHourCode(excelData.getCode()),
                        excelData.getDescription(),
                        WorkHourType.fromCode(excelData.getType()),
                        creator
                );
                // 添加到工时模板列表
                workHourFormatEntities.add(entity);
                // 添加到结果列表
                results.add(WorkHourFormatBatchUploadResultEntity.builder()
                        .rowNumber(rowNumber)
                        .code(excelData.getCode())
                        .description(excelData.getDescription())
                        .type(excelData.getType())
                        .success(true)
                        .build());
            }
            // 批量保存工时模板草稿
            if (!workHourFormatEntities.isEmpty()) {
                self.batchSaveWorkHourFormatDraft(workHourFormatEntities, CurrentUserContext.sessionId(), CurrentUserContext.scopeId());
            }
            log.info("批量上传工时模板草稿完成，成功: {}, 失败: {}",
                    results.stream().filter(WorkHourFormatBatchUploadResultEntity::getSuccess).count(),
                    results.stream().filter(r -> !r.getSuccess()).count());

            return results;
        } catch (IOException e) {
            log.error("解析Excel文件失败", e);
            throw new AppException(ResponseCode.EXCEL_PARSE_ERROR);
        } catch (Exception e) {
            log.error("批量上传工时模板失败", e);
            throw new AppException(ResponseCode.UN_ERROR);
        }
    }

    @Override
    public void uploadTemplate(MultipartFile file) {
        log.info("上传工时模板文件 fileName={}", file.getOriginalFilename());
        workHourFormatRepository.uploadTemplate(file);
    }

    @Override
    public int clearEditor(Long bizKey, String editor) {
        log.info("清除工时模板编辑人 bizKey={}, editor={}", bizKey, editor);
        return workHourFormatRepository.removeEditor(new WorkHourFormatId(bizKey), editor);
    }

    @Override
    public boolean occupyAtomic(WorkHourFormatId workHourFormatId, String editor) {
        log.info("占用工时模板编辑锁 id={}, editor={}", workHourFormatId.getId(), editor);
        return workHourFormatRepository.occupyAtomic(workHourFormatId, editor);
    }

    /**
     * 保存工时模板草稿
     */
    private WorkHourFormatEntity saveWorkHourFormatDraft(
            WorkHourFormatEntity workHourFormatEntity,
            Long targetId,
            Long sessionId,
            String scopeId,
            String opType,
            String remark) {
        try {
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.WORK_HOUR_FORMAT.name(),
                    CurrentUserContext.username(),
                    opType,
                    targetId,
                    null,
                    objectMapper.writeValueAsString(workHourFormatEntity),
                    Status.ENABLED.name(),
                    remark);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        return workHourFormatEntity;
    }

    /**
     * 批量保存工时模板草稿
     */
    @Transactional(rollbackFor = Exception.class)
    protected void batchSaveWorkHourFormatDraft(List<WorkHourFormatEntity> workHourFormatEntities, Long sessionId, String scopeId) {
        log.info("批量保存工时模板草稿 count={}", workHourFormatEntities.size());
        // 批量保存对应草稿
        for (WorkHourFormatEntity workHourFormatEntity : workHourFormatEntities) {
            saveWorkHourFormatDraft(workHourFormatEntity, null, sessionId, scopeId, EditType.CREATE.name(), "批量创建工时模板");
        }
    }

    /**
     * 验证工时模板是否存在
     */
    private WorkHourFormatEntity validateWorkHourFormat(WorkHourFormatId workHourFormatId) {
        return workHourFormatRepository.findById(workHourFormatId)
                .orElseThrow(() -> new AppException(ResponseCode.WORK_HOUR_FORMAT_NOT_FOUND_ERROR));
    }

    /**
     * 删除工时模板（带草稿）
     */
    private void deleteWithDraft(WorkHourFormatEntity workHourFormatEntity, Long sessionId, String scopeId) {
        try {
            // 记录原始内容
            String originContent = objectMapper.writeValueAsString(workHourFormatEntity);
            workHourFormatEntity.delete();
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.WORK_HOUR_FORMAT.name(),
                    CurrentUserContext.username(),
                    EditType.DELETE.name(),
                    workHourFormatEntity.getId().getId(),
                    originContent,
                    objectMapper.writeValueAsString(workHourFormatEntity),
                    Status.ENABLED.name(),
                    "删除工时模板");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
