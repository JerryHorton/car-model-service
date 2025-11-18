package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.workhour.adapter.repository.IWorkHourRepository;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.SubWorkHourTemplateInfo;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourExcelData;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.*;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时命令服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class WorkHourCommandService implements IWorkHourCommandService {

    private final IWorkHourRepository workHourRepository;
    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    @Resource
    @Lazy
    private WorkHourCommandService self;

    public WorkHourCommandService(
            IWorkHourRepository workHourRepository,
            IEditDraftService editDraftService,
            ObjectMapper objectMapper) {
        this.workHourRepository = workHourRepository;
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    @Override
    public WorkHourEntity createMainWorkHour(WorkHourEntity workHourEntity) {
        // 不再检查编码唯一性
        return workHourRepository.save(workHourEntity);
    }

    @Override
    public WorkHourEntity createMainWorkHourDraft(WorkHourEntity workHourEntity, Long sessionId, String scopeId) {
        // 不再检查编码唯一性
        return saveWorkHourDraft(workHourEntity, null, sessionId, scopeId, EditType.CREATE.name(), "创建主工时");
    }

    @Override
    public WorkHourEntity createSubWorkHour(WorkHourEntity subWorkHour) {
        // 不再检查编码唯一性
        // 检查父工时是否存在
        WorkHourEntity parentWorkHour = validateWorkHour(subWorkHour.getParentId());
        // 检查父工时是否为主工时
        if (!parentWorkHour.isMainWorkHour()) {
            throw new AppException(ResponseCode.PARENT_WORK_HOUR_MUST_BE_MAIN_ERROR);
        }

        return workHourRepository.save(subWorkHour);
    }

    @Override
    public WorkHourEntity createSubWorkHourDraft(WorkHourEntity subWorkHour, Long sessionId, String scopeId) {
        // 不再检查编码唯一性
        // 检查父工时是否存在
        WorkHourEntity parentWorkHour = validateWorkHour(subWorkHour.getParentId());
        // 检查父工时是否为主工时
        if (!parentWorkHour.isMainWorkHour()) {
            throw new AppException(ResponseCode.PARENT_WORK_HOUR_MUST_BE_MAIN_ERROR);
        }
        self.batchSaveSubWorkHourDraft(List.of(subWorkHour), sessionId, scopeId);

        return subWorkHour;
    }

    @Override
    public WorkHourEntity updateWorkHour(
            WorkHourId workHourId,
            String code,
            String description,
            BigDecimal standardHours,
            Integer stepOrder,
            Status status) {
        WorkHourEntity workHourEntity = validateWorkHour(workHourId);
        workHourEntity.update(code, description, standardHours, stepOrder, status);
        workHourRepository.update(workHourEntity);

        return workHourEntity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkHourEntity updateWorkHourWithDraft(
            WorkHourId workHourId,
            String code,
            String description,
            BigDecimal standardHours,
            Integer stepOrder,
            Status status,
            Long sessionId,
            String scopeId) {
        String username = CurrentUserContext.username();
        WorkHourEntity workHourEntity = validateWorkHour(sessionId, scopeId, workHourId);
        try {
            String originContent = objectMapper.writeValueAsString(workHourEntity);
            // 更改状态
            workHourEntity.setStatus(status == null ? workHourEntity.getStatus() : status);
            // 如果是子工时，且标准工时有变更，需更新主工时的标准工时
            if (workHourEntity.isSubWorkHour() && !Objects.equals(workHourEntity.getStandardHours(), standardHours)) {
                // 更新主工时的标准工时
                WorkHourEntity parentWorkHour = validateWorkHour(workHourEntity.getParentId());
                String parentOriginContent = objectMapper.writeValueAsString(parentWorkHour);
                parentWorkHour.setStandardHours(parentWorkHour.getStandardHours().subtract(workHourEntity.getStandardHours().subtract(standardHours == null ? BigDecimal.ZERO : standardHours)));
                editDraftService.appendDraft(
                        sessionId,
                        scopeId,
                        BizType.WORK_HOUR.name(),
                        username,
                        EditType.UPDATE.name(),
                        parentWorkHour.getId().getId(),
                        parentOriginContent,
                        objectMapper.writeValueAsString(parentWorkHour),
                        Status.ENABLED.name(),
                        "更新工时");
            }
            // 保存对应草稿
            workHourEntity.update(code, description, standardHours, stepOrder, status);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.WORK_HOUR.name(),
                    username,
                    EditType.UPDATE.name(),
                    workHourEntity.getId().getId(),
                    originContent,
                    objectMapper.writeValueAsString(workHourEntity),
                    Status.ENABLED.name(),
                    "更新工时");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return workHourEntity;
    }

    @Override
    public boolean enableWorkHour(WorkHourId workHourId) {
        updateWorkHour(workHourId, null, null, null, null, Status.ENABLED);
        return true;
    }

    @Override
    public boolean enableWorkHourWithDraft(WorkHourId workHourId) {
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        self.updateWorkHourWithDraft(workHourId, null, null, null, null, Status.ENABLED, sessionId, scopeId);
        return true;
    }

    @Override
    public boolean disableWorkHour(WorkHourId workHourId) {
        updateWorkHour(workHourId, null, null, null, null, Status.DISABLED);
        return true;
    }

    @Override
    public boolean disableWorkHourWithDraft(WorkHourId workHourId) {
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        self.updateWorkHourWithDraft(workHourId, null, null, null, null, Status.DISABLED, sessionId, scopeId);
        return true;
    }

    @Override
    public boolean deleteWorkHour(WorkHourId workHourId) {
        WorkHourEntity workHourEntity = validateWorkHour(workHourId);
        // 如果是主工时，检查是否有子工时
        if (workHourEntity.isMainWorkHour()) {
            List<WorkHourEntity> subWorkHours = workHourRepository.findByParentId(workHourId);
            for (WorkHourEntity subWorkHour : subWorkHours) {
                workHourEntity.delete();
                workHourRepository.update(subWorkHour);
            }
        }
        workHourEntity.delete();
        workHourRepository.update(workHourEntity);

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteWorkHourWithDraft(WorkHourId workHourId) {
        Long sessionId = CurrentUserContext.sessionId();
        String scopeId = CurrentUserContext.scopeId();
        WorkHourEntity workHourEntity = validateWorkHour(sessionId, scopeId, workHourId);
        // 如果是主工时，检查是否有子工时
        if (workHourEntity.isMainWorkHour()) {
            List<WorkHourEntity> subWorkHours = workHourRepository.findByParentId(workHourId);
            for (WorkHourEntity subWorkHour : subWorkHours) {
                deleteWithDraft(subWorkHour, sessionId, scopeId);
            }
        }
        deleteWithDraft(workHourEntity, sessionId, scopeId);

        return true;
    }

    @Override
    public List<WorkHourBatchUploadResultEntity> batchUploadSubWorkHoursDraft(MultipartFile file, WorkHourId parentId, String creator) {
        try {
            // 验证父工时是否存在且为主工时
            WorkHourEntity parentWorkHour = validateWorkHour(parentId);
            if (!parentWorkHour.isMainWorkHour()) {
                throw new AppException(ResponseCode.PARENT_WORK_HOUR_MUST_BE_MAIN_ERROR);
            }
            // 初始化结果列表
            List<WorkHourBatchUploadResultEntity> results = new ArrayList<>();
            // 子工时列表
            List<WorkHourEntity> subWorkHourEntities = new ArrayList<>();
            // 读取Excel文件
            List<WorkHourExcelData> excelDataList = workHourRepository.readWorkHourExcel(file);
            // 批量处理数据
            for (int i = 0; i < excelDataList.size(); i++) {
                WorkHourExcelData excelData = excelDataList.get(i);
                int rowNumber = i + 2; // Excel行号从2开始（第1行是标题）
                // 验证数据
                String errorMessage = workHourRepository.validateWorkHourExcelData(excelData);
                if (null != errorMessage) {
                    results.add(WorkHourBatchUploadResultEntity.builder()
                            .rowNumber(rowNumber)
                            .code(excelData.getCode())
                            .description(excelData.getDescription())
                            .standardHours(excelData.getStandardHours())
                            .stepOrder(excelData.getStepOrder())
                            .success(false)
                            .errorMessage(errorMessage)
                            .build());
                    continue;
                }
                // 检查工时代码是否已存在
                if (workHourRepository.existsByCode(new WorkHourCode(excelData.getCode()))) {
                    results.add(WorkHourBatchUploadResultEntity.builder()
                            .rowNumber(rowNumber)
                            .code(excelData.getCode())
                            .description(excelData.getDescription())
                            .standardHours(excelData.getStandardHours())
                            .stepOrder(excelData.getStepOrder())
                            .success(false)
                            .errorMessage("工时代码已存在")
                            .build());
                    continue;
                }
                // 创建子工时
                WorkHourEntity workHourEntity = WorkHourEntity.create(
                        new WorkHourCode(excelData.getCode()),
                        excelData.getDescription(),
                        new BigDecimal(excelData.getStandardHours()),
                        WorkHourType.SUB,
                        parentId,
                        Integer.parseInt(excelData.getStepOrder()),
                        creator
                );
                // 添加到子工时列表
                subWorkHourEntities.add(workHourEntity);
                // 添加到结果列表
                results.add(WorkHourBatchUploadResultEntity.builder()
                        .rowNumber(rowNumber)
                        .code(excelData.getCode())
                        .description(excelData.getDescription())
                        .standardHours(excelData.getStandardHours())
                        .stepOrder(excelData.getStepOrder())
                        .success(true)
                        .workHourId(workHourEntity.getId().getId())
                        .build());
            }
            // 批量保存子工时草稿
            self.batchSaveSubWorkHourDraft(subWorkHourEntities, CurrentUserContext.sessionId(), CurrentUserContext.scopeId());

            return results;
        } catch (Exception e) {
            log.error("批量上传子工时失败", e);
            throw new AppException(ResponseCode.UN_ERROR);
        }
    }

    @Override
    public void uploadTemplate(MultipartFile file) {
        workHourRepository.uploadTemplate(file);
    }

    private WorkHourEntity saveWorkHourDraft(WorkHourEntity workHourEntity, Long targetId, Long sessionId, String scopeId, String opType, String remark) {
        // 保存对应草稿
        try {
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.WORK_HOUR.name(),
                    CurrentUserContext.username(),
                    opType,
                    targetId,
                    null,
                    objectMapper.writeValueAsString(workHourEntity),
                    Status.ENABLED.name(),
                    remark);
        } catch (JsonProcessingException e) {
            throw new RuntimeException(e);
        }

        return workHourEntity;
    }

    @Transactional(rollbackFor = Exception.class)
    protected void batchSaveSubWorkHourDraft(List<WorkHourEntity> subWorkHourEntities, Long sessionId, String scopeId) {
        // 计算子工时总工时
        BigDecimal totalStandardHours = BigDecimal.ZERO;
        // 批量保存对应草稿
        for (WorkHourEntity workHourEntity : subWorkHourEntities) {
            saveWorkHourDraft(workHourEntity, null, sessionId, scopeId, EditType.CREATE.name(), "创建子工时");
            totalStandardHours = totalStandardHours.add(workHourEntity.getStandardHours());
        }
        // 更新父工时草稿总工时
        WorkHourEntity parentWorkHour = workHourRepository.findById(subWorkHourEntities.get(0).getParentId()).orElseThrow(() -> new AppException(ResponseCode.PARENT_WORK_HOUR_NOT_FOUND_ERROR));
        parentWorkHour.setStandardHours(parentWorkHour.getStandardHours().add(totalStandardHours));
        saveWorkHourDraft(parentWorkHour, parentWorkHour.getId().getId(), sessionId, scopeId, EditType.UPDATE.name(), "更新主工时");
    }

    private WorkHourEntity validateWorkHour(Long sessionId, String scopeId, WorkHourId workHourId) {
        Optional<EditDraftEntity> draftOpt = editDraftService.findDraftByTargetId(sessionId, scopeId, workHourId.getId(), BizType.WORK_HOUR);
        if (draftOpt.isEmpty()) {
            return validateWorkHour(workHourId);
        }
        EditDraftEntity draft = draftOpt.get();

        return JSON.parseObject(draft.getNewContent(), new TypeReference<WorkHourEntity>() {
        }.getType());
    }

    private WorkHourEntity validateWorkHour(WorkHourId workHourId) {
        Optional<WorkHourEntity> workHourOpt = workHourRepository.findById(workHourId);
        if (workHourOpt.isEmpty()) {
            throw new AppException(ResponseCode.WORK_HOUR_NOT_FOUND_ERROR);
        }

        return workHourOpt.get();
    }

    private void deleteWithDraft(WorkHourEntity workHourEntity, Long sessionId, String scopeId) {
        try {
            String originContent = objectMapper.writeValueAsString(workHourEntity);
            workHourEntity.delete();
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.WORK_HOUR.name(),
                    CurrentUserContext.username(),
                    EditType.DELETE.name(),
                    workHourEntity.getId().getId(),
                    originContent,
                    objectMapper.writeValueAsString(workHourEntity),
                    Status.ENABLED.name(),
                    "删除工时");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

    }

    @Override
    public int clearEditor(Long bizKey, String editor) {
        return workHourRepository.removeEditor(new WorkHourId(bizKey), editor);
    }

    @Override
    public boolean occupyAtomic(WorkHourId workHourId, String editor) {
        return workHourRepository.occupyAtomic(workHourId, editor);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public WorkHourEntity createWorkHourTreeFromTemplateDraft(
            String mainCode,
            String mainDescription,
            List<SubWorkHourTemplateInfo> subWorkHourInfos,
            Long partId,
            Long usageId,
            Long sessionId,
            String scopeId,
            String creator) {
        log.info("从模板创建工时树 mainCode={}, partId={}, usageId={}, creator={}, subWorkHoursCount={}",
                mainCode, partId, usageId, creator, subWorkHourInfos != null ? subWorkHourInfos.size() : 0);
        // 1. 验证子工时列表不为空
        if (subWorkHourInfos == null || subWorkHourInfos.isEmpty()) {
            throw new AppException("子工时列表不能为空");
        }
        // 2. 按 stepOrder 排序子工时
        List<SubWorkHourTemplateInfo> sortedSubWorkHours = subWorkHourInfos.stream()
                .sorted(Comparator.comparing(SubWorkHourTemplateInfo::getStepOrder))
                .toList();
        // 3. 计算主工时的标准工时 = 所有子工时之和
        BigDecimal mainStandardHours = sortedSubWorkHours.stream()
                .map(SubWorkHourTemplateInfo::getStandardHours)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        // 4. 创建主工时实体
        WorkHourEntity mainWorkHour = WorkHourEntity.create(
                new WorkHourCode(mainCode),
                mainDescription,
                mainStandardHours,
                WorkHourType.MAIN,
                null,  // parentId
                null,  // stepOrder
                creator
        );
        mainWorkHour.setPartId(partId);
        mainWorkHour.setUsageId(usageId);
        // 设置状态为DRAFT
        mainWorkHour.setStatus(Status.DRAFT);
        // 5. 先保存主工时到数据库（获取ID）
        mainWorkHour = workHourRepository.save(mainWorkHour);
        log.info("主工时已保存到数据库，ID={}", mainWorkHour.getId().getId());
        // 6. 创建主工时草稿（有targetId）
        saveWorkHourDraft(
                mainWorkHour,
                mainWorkHour.getId().getId(),  // targetId = 主工时ID
                sessionId,
                scopeId,
                EditType.CREATE.name(),
                "从模板创建主工时"
        );
        // 7. 批量创建子工时
        List<WorkHourEntity> subWorkHourEntities = new ArrayList<>();
        for (SubWorkHourTemplateInfo subInfo : sortedSubWorkHours) {
            // 创建子工时实体
            WorkHourEntity subWorkHour = WorkHourEntity.create(
                    new WorkHourCode(subInfo.getCode()),
                    subInfo.getDescription(),
                    subInfo.getStandardHours(),
                    WorkHourType.SUB,
                    mainWorkHour.getId(),  // 设置父ID
                    subInfo.getStepOrder(),
                    creator
            );
            subWorkHour.setPartId(partId);
            subWorkHour.setUsageId(usageId);
            // 设置状态为DRAFT
            subWorkHour.setStatus(Status.DRAFT);
            // 保存子工时到数据库
            subWorkHour = workHourRepository.saveWithoutUpdatingParent(subWorkHour);
            log.info("子工时已保存到数据库，ID={}, stepOrder={}", subWorkHour.getId().getId(), subInfo.getStepOrder());
            // 创建子工时草稿（有targetId）
            saveWorkHourDraft(
                    subWorkHour,
                    subWorkHour.getId().getId(),  // targetId = 子工时ID
                    sessionId,
                    scopeId,
                    EditType.CREATE.name(),
                    "从模板创建子工时"
            );
            subWorkHourEntities.add(subWorkHour);
        }
        // 8. 设置子工时列表到主工时
        mainWorkHour.setChildren(subWorkHourEntities);
        log.info("从模板创建工时树成功 mainCode={}, 主工时ID={}, 子工时数量={}",
                mainCode, mainWorkHour.getId().getId(), subWorkHourEntities.size());

        return mainWorkHour;
    }

}