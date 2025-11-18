package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IWorkHourService;
import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;
import cn.cug.sxy.domain.draft.service.EditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.merge.WorkHourDraftMerge;
import cn.cug.sxy.domain.part.model.valobj.PartId;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.SubWorkHourTemplateInfo;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourPage;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.domain.workhour.service.IWorkHourCommandService;
import cn.cug.sxy.domain.workhour.service.IWorkHourQueryService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.trigger.http.util.DraftQueryHelper;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import cn.cug.sxy.types.utils.TemplateFileUtil;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时控制器
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/workhour/")
public class WorkHourController implements IWorkHourService {

    private final IWorkHourQueryService workHourQueryService;
    private final IWorkHourCommandService workHourCommandService;
    private final WorkHourDraftMerge workHourDraftMerge;
    private final ToVOConverter toVOConverter;
    private final EditDraftService editDraftService;

    public WorkHourController(
            IWorkHourQueryService workHourQueryService,
            IWorkHourCommandService workHourCommandService,
            WorkHourDraftMerge workHourDraftMerge,
            ToVOConverter toVOConverter, EditDraftService editDraftService) {
        this.workHourQueryService = workHourQueryService;
        this.workHourCommandService = workHourCommandService;
        this.workHourDraftMerge = workHourDraftMerge;
        this.toVOConverter = toVOConverter;
        this.editDraftService = editDraftService;
    }

    @RequestMapping(value = "create_main", method = RequestMethod.POST)
    @Override
    public Response<WorkHourVO> createMainWorkHour(@RequestBody @Valid WorkHourCreateRequestDTO requestDTO) {
        log.info("创建主工时 code={}, description={}, type={}, creator={}",
                requestDTO.getCode(), requestDTO.getDescription(), requestDTO.getType(), requestDTO.getCreator());

        return ControllerHelper.execute(() -> {
            WorkHourEntity workHourEntity = WorkHourEntity.create(
                    new WorkHourCode(requestDTO.getCode()),
                    requestDTO.getDescription(),
                    null,
                    WorkHourType.fromCode(requestDTO.getType()),
                    null,
                    null,
                    requestDTO.getCreator()
            );
            // 创建主工时
            workHourEntity = workHourCommandService.createMainWorkHourDraft(workHourEntity, CurrentUserContext.sessionId(), CurrentUserContext.scopeId());
            WorkHourVO workHourVO = toVOConverter.convertToWorkHourVO(workHourEntity);
            log.info("创建主工时成功 , code={}", requestDTO.getCode());

            return workHourVO;
        }, "创建主工时 code=" + requestDTO.getCode());
    }

    @RequestMapping(value = "create_sub", method = RequestMethod.POST)
    @Override
    public Response<WorkHourVO> createSubWorkHour(@RequestBody @Valid WorkHourCreateRequestDTO requestDTO) {
        log.info("创建子工时 code={}, parentId={}, stepOrder={}, creator={}",
                requestDTO.getCode(), requestDTO.getParentId(), requestDTO.getStepOrder(), requestDTO.getCreator());

        return ControllerHelper.execute(() -> {
            WorkHourEntity workHourEntity = WorkHourEntity.create(
                    new WorkHourCode(requestDTO.getCode()),
                    requestDTO.getDescription(),
                    requestDTO.getStandardHours(),
                    WorkHourType.fromCode(requestDTO.getType()),
                    new WorkHourId(requestDTO.getParentId()),
                    requestDTO.getStepOrder(),
                    requestDTO.getCreator()
            );
            // 创建子工时
            workHourEntity = workHourCommandService.createSubWorkHourDraft(workHourEntity, CurrentUserContext.sessionId(), CurrentUserContext.scopeId());
            WorkHourVO workHourVO = toVOConverter.convertToWorkHourVO(workHourEntity);
            log.info("创建子工时成功 code={}", requestDTO.getCode());

            return workHourVO;
        }, "创建子工时 code=" + requestDTO.getCode());
    }

    @RequestMapping(value = "batch_upload_sub", method = RequestMethod.POST)
    @Override
    public Response<List<WorkHourBatchUploadResultVO>> batchUploadSubWorkHours(
            @RequestParam("file") MultipartFile file,
            @RequestParam("parentId") Long parentId,
            @RequestParam("creator") String creator) {
        log.info("批量上传子工时 parentId={}, creator={}, fileName={}, fileSize={}",
                parentId, creator, file.getOriginalFilename(), file.getSize());

        return ControllerHelper.execute(() -> {
            // 验证文件
            if (file.isEmpty()) {
                throw new AppException("上传文件不能为空");
            }
            // 验证文件类型
            String fileName = file.getOriginalFilename();
            if (fileName == null || (!fileName.endsWith(".xlsx") && !fileName.endsWith(".xls"))) {
                throw new AppException("只支持Excel文件格式(.xlsx/.xls)");
            }
            // 验证文件大小（限制为5MB）
            if (file.getSize() > 5 * 1024 * 1024) {
                throw new AppException("文件大小不能超过5MB");
            }
            // 调用服务处理批量上传
            List<WorkHourBatchUploadResultEntity> results = workHourCommandService.batchUploadSubWorkHoursDraft(
                    file, new WorkHourId(parentId), creator);
            log.info("批量上传子工时成功 parentId={}, 处理记录数={}", parentId, results.size());

            return results.stream().map(toVOConverter::convertToWorkHourBatchUploadResultVO).collect(Collectors.toList());
        }, "批量上传子工时 parentId=" + parentId);
    }

    @RequestMapping(value = "upload_template", method = RequestMethod.POST)
    public Response<Boolean> uploadTemplate(@RequestParam("file") MultipartFile file) {
        log.info("上传工时批量上传模板 fileName={}, fileSize={}",
                file.getOriginalFilename(), file.getSize());

        return ControllerHelper.executeWithFailureData(() -> {
            // 验证文件
            TemplateFileUtil.validateTemplateFile(file);
            // 调用服务上传模板
            workHourCommandService.uploadTemplate(file);
            log.info("工时批量上传模板上传成功");
            return true;
        }, "上传工时批量上传模板 fileName=" + file.getOriginalFilename(), false);
    }

    @RequestMapping(value = "download_template", method = RequestMethod.GET)
    @Override
    public ResponseEntity<byte[]> downloadTemplate() {
        try {
            log.info("下载工时批量上传模板");
            // 从MinIO获取模板文件
            byte[] templateData = workHourQueryService.getWorkHourTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            String filename = "工时批量上传模板.xlsx";
            String encodedFilename = UriUtils.encode(filename, StandardCharsets.UTF_8);
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename);
            headers.setContentLength(templateData.length);
            log.info("工时批量上传模板下载成功，文件大小: {} bytes", templateData.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(templateData);
        } catch (Exception e) {
            log.error("下载工时批量上传模板失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @RequestMapping(value = "update", method = RequestMethod.POST)
    @Override
    public Response<WorkHourVO> updateWorkHour(@RequestBody @Valid WorkHourUpdateRequestDTO requestDTO) {
        log.info("更新工时 workHourId={}", requestDTO.getWorkHourId());

        return ControllerHelper.execute(() -> {
            WorkHourEntity workHourEntity = workHourCommandService.updateWorkHourWithDraft(
                    new WorkHourId(requestDTO.getWorkHourId()),
                    requestDTO.getCode(),
                    requestDTO.getDescription(),
                    requestDTO.getStandardHours(),
                    requestDTO.getStepOrder(),
                    null,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            WorkHourVO workHourVO = toVOConverter.convertToWorkHourVO(workHourEntity);
            log.info("更新工时成功 workHourId={}", requestDTO.getWorkHourId());

            return workHourVO;
        }, "更新工时 workHourId=" + requestDTO.getWorkHourId());
    }

    @RequestMapping(value = "query_main", method = RequestMethod.POST)
    @Override
    public Response<WorkHourBasePageVO> queryMainWorkHours(@RequestBody @Valid WorkHourQueryRequestDTO requestDTO) {
        // 分页参数
        int pageNo = requestDTO.getPageNo() != null ? requestDTO.getPageNo() : 1;
        int pageSize = requestDTO.getPageSize() != null ? requestDTO.getPageSize() : 10;
        String statusStr = requestDTO.getStatus();
        String codeKeyword = requestDTO.getCodeKeyword();
        Long usageId = requestDTO.getUsageId();
        log.info("查询主工时 usageId={}, statusStr={}, codeKeyword={}, pageNo={}, pageSize={}",
                usageId, statusStr, codeKeyword, pageNo, pageSize);

        return ControllerHelper.execute(() -> {
            WorkHourPage workHourPage = workHourQueryService.getMainWorkHours(usageId, codeKeyword, statusStr != null ? Status.fromCode(statusStr) : null, pageNo, pageSize);
            List<WorkHourEntity> mergedWorkHourEntities = workHourDraftMerge.mergeList(workHourPage.getWorkHours());
            List<WorkHourVO> workHourVOs = mergedWorkHourEntities.stream()
                    .map(toVOConverter::convertToWorkHourVO)
                    .collect(Collectors.toList());
            log.info("查询主工时成功，数量={}", workHourVOs.size());

            return WorkHourBasePageVO.builder()
                    .pageNo(workHourPage.getCurrentPage())
                    .pageSize(pageSize)
                    .total(workHourPage.getTotal())
                    .totalPages(workHourPage.getTotalPages())
                    .workHours(workHourVOs)
                    .build();
        }, "查询主工时");
    }

    @RequestMapping(value = "query_sub", method = RequestMethod.GET)
    @Override
    public Response<List<WorkHourVO>> querySubWorkHoursByParentId(@RequestParam Long parentId) {
        log.info("根据父ID查询子工时 parentId={}", parentId);

        return ControllerHelper.execute(() -> {
            List<WorkHourEntity> workHourEntities = workHourQueryService.getByParentId(new WorkHourId(parentId));
            List<WorkHourEntity> mergedWorkHourEntities = workHourDraftMerge.mergeList(workHourEntities);
            List<WorkHourVO> workHourVOs = mergedWorkHourEntities.stream()
                    .map(toVOConverter::convertToWorkHourVO)
                    .collect(Collectors.toList());
            log.info("根据父ID查询子工时成功 parentId={}, 数量={}", parentId, workHourVOs.size());

            return workHourVOs;
        }, "根据父ID查询子工时 parentId=" + parentId);
    }

    @RequestMapping(value = "query_tree", method = RequestMethod.GET)
    @Override
    public Response<WorkHourTreeVO> queryWorkHourTree(@RequestParam Long workHourId) {
        log.info("查询工时树结构 workHourId={}", workHourId);

        return ControllerHelper.execute(() -> {
            WorkHourEntity workHourEntity = workHourQueryService.getWorkHourTree(new WorkHourId(workHourId));
            WorkHourTreeVO workHourTreeVO = toVOConverter.convertToWorkHourTreeVO(workHourEntity);
            log.info("查询工时树结构成功 workHourId={}", workHourId);

            return workHourTreeVO;
        }, "查询工时树结构 workHourId=" + workHourId);
    }

    @RequestMapping(value = "detail", method = RequestMethod.POST)
    @Override
    public Response<WorkHourVO> queryWorkHourDetail(@RequestBody @Valid WorkHourDetailQueryRequestDTO requestDTO) {
        Long workHourId = requestDTO.getWorkHourId();
        Boolean isDraft = requestDTO.getIsDraft() != null ? requestDTO.getIsDraft() : true;
        log.info("查询工时详情 workHourId={}, isDraft={}", workHourId, isDraft);

        return ControllerHelper.execute(() -> {
            // 查询正式数据
            WorkHourEntity workHourEntity = workHourQueryService.getById(new WorkHourId(workHourId));
            if (workHourEntity == null) {
                throw new AppException(ResponseCode.WORK_HOUR_NOT_FOUND_ERROR);
            }
            // 合并草稿结果
            if (isDraft) {
                workHourEntity = workHourDraftMerge.merge(workHourEntity);
            }
            WorkHourVO workHourVO = toVOConverter.convertToWorkHourVO(workHourEntity);
            log.info("查询工时详情成功 workHourId={}, isDraft={}", workHourId, isDraft);

            return workHourVO;
        }, "查询工时详情 workHourId=" + workHourId);
    }

    @RequestMapping(value = "query_draft", method = RequestMethod.POST)
    @Override
    public Response<WorkHourDraftPageVO> queryWorkHourDraft(@RequestBody @Valid EditDraftQueryRequestDTO requestDTO) {
        return DraftQueryHelper.queryDraftWithCustomPageVO(
                requestDTO,
                editDraftService,
                toVOConverter::convertToWorkHourDraftVO,
                (draftVOs, total, pageNo, pageSize, totalPages) ->
                        WorkHourDraftPageVO.builder()
                                .workHourDrafts(draftVOs)
                                .total(total)
                                .pageNo(pageNo)
                                .pageSize(pageSize)
                                .totalPages(totalPages)
                                .build(),
                "工时模板"
        );
    }

    @RequestMapping(value = "query_by_part", method = RequestMethod.GET)
    @Override
    public Response<List<WorkHourTreeVO>> queryWorkHourTreesByPartId(@RequestParam Long partId) {
        log.info("根据备件ID查询工时树列表 partId={}", partId);

        return ControllerHelper.execute(() -> {
            List<WorkHourEntity> workHourEntities = workHourQueryService.getWorkHourTreeByPartId(
                    new PartId(partId));
            // 合并草稿
            List<WorkHourEntity> mergedWorkHourEntities = workHourDraftMerge.mergeList(workHourEntities);
            // 转换为VO列表
            List<WorkHourTreeVO> workHourTreeVOs = mergedWorkHourEntities.stream()
                    .map(toVOConverter::convertToWorkHourTreeVO)
                    .collect(Collectors.toList());
            log.info("根据备件ID查询工时树列表成功 partId={}, 数量={}", partId, workHourTreeVOs.size());

            return workHourTreeVOs;
        }, "根据备件ID查询工时树列表 partId=" + partId);
    }

    @RequestMapping(value = "enable", method = RequestMethod.POST)
    @Override
    public Response<Boolean> enableWorkHour(@RequestParam Long workHourId) {
        log.info("启用工时 workHourId={}", workHourId);

        return ControllerHelper.execute(() -> {
            boolean result = workHourCommandService.enableWorkHourWithDraft(new WorkHourId(workHourId));
            log.info("启用工时成功 workHourId={}", workHourId);

            return result;
        }, "启用工时 workHourId=" + workHourId);
    }

    @RequestMapping(value = "disable", method = RequestMethod.POST)
    @Override
    public Response<Boolean> disableWorkHour(@RequestParam Long workHourId) {
        log.info("禁用工时 workHourId={}", workHourId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = workHourCommandService.disableWorkHourWithDraft(new WorkHourId(workHourId));
            log.info("禁用工时成功 workHourId={}", workHourId);
            return result;
        }, "禁用工时 workHourId=" + workHourId, false);
    }

    @RequestMapping(value = "delete", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteWorkHour(@RequestParam Long workHourId) {
        log.info("删除工时 workHourId={}", workHourId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = workHourCommandService.deleteWorkHourWithDraft(new WorkHourId(workHourId));
            log.info("删除工时成功 workHourId={}", workHourId);
            return result;
        }, "删除工时 workHourId=" + workHourId, false);
    }

    @RequestMapping(value = "create_from_template", method = RequestMethod.POST)
    @Override
    public Response<WorkHourTreeVO> createWorkHourTreeFromTemplate(@RequestBody @Valid WorkHourCreateFromTemplateRequestDTO requestDTO) {
        log.info("从模板创建工时树 mainCode={}, partId={}, usageId={}, creator={}, subWorkHoursCount={}",
                requestDTO.getMainCode(), requestDTO.getPartId(),
                requestDTO.getUsageId(),
                requestDTO.getCreator(), requestDTO.getSubWorkHours().size());

        return ControllerHelper.execute(() -> {
            // 在Controller层将DTO转换为领域对象
            List<SubWorkHourTemplateInfo> subWorkHourInfos = requestDTO.getSubWorkHours().stream()
                    .map(dto -> new SubWorkHourTemplateInfo(
                            dto.getCode(),
                            dto.getDescription(),
                            dto.getStandardHours(),
                            dto.getStepOrder()
                    ))
                    .collect(Collectors.toList());
            // 调用领域服务
            WorkHourEntity workHourEntity = workHourCommandService.createWorkHourTreeFromTemplateDraft(
                    requestDTO.getMainCode(),
                    requestDTO.getMainDescription(),
                    subWorkHourInfos,
                    requestDTO.getPartId(),
                    requestDTO.getUsageId(),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId(),
                    requestDTO.getCreator()
            );
            // 转换为VO（需要合并草稿）
            WorkHourTreeVO workHourTreeVO = toVOConverter.convertToWorkHourTreeVO(workHourEntity);
            log.info("从模板创建工时树成功 mainCode={}", requestDTO.getMainCode());

            return workHourTreeVO;
        }, "从模板创建工时树 mainCode=" + requestDTO.getMainCode());
    }

} 