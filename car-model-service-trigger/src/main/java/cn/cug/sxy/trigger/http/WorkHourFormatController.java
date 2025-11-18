package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IWorkHourFormatService;
import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.WorkHourFormatBatchUploadResultVO;
import cn.cug.sxy.api.vo.WorkHourFormatDraftPageVO;
import cn.cug.sxy.api.vo.WorkHourFormatPageVO;
import cn.cug.sxy.api.vo.WorkHourFormatVO;
import cn.cug.sxy.domain.draft.service.EditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.merge.WorkHourFormatDraftMerge;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatPage;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.domain.workhour.service.IWorkHourFormatCommandService;
import cn.cug.sxy.domain.workhour.service.IWorkHourFormatQueryService;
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
 * @Date 2025/10/15 10:00
 * @Description 工时模板控制器
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/workhour-format/")
public class WorkHourFormatController implements IWorkHourFormatService {

    private final IWorkHourFormatQueryService workHourFormatQueryService;
    private final IWorkHourFormatCommandService workHourFormatCommandService;
    private final WorkHourFormatDraftMerge workHourFormatDraftMerge;
    private final ToVOConverter toVOConverter;
    private final EditDraftService editDraftService;

    public WorkHourFormatController(
            IWorkHourFormatQueryService workHourFormatQueryService,
            IWorkHourFormatCommandService workHourFormatCommandService,
            WorkHourFormatDraftMerge workHourFormatDraftMerge,
            ToVOConverter toVOConverter,
            EditDraftService editDraftService) {
        this.workHourFormatQueryService = workHourFormatQueryService;
        this.workHourFormatCommandService = workHourFormatCommandService;
        this.workHourFormatDraftMerge = workHourFormatDraftMerge;
        this.toVOConverter = toVOConverter;
        this.editDraftService = editDraftService;
    }

    @RequestMapping(value = "create", method = RequestMethod.POST)
    @Override
    public Response<WorkHourFormatVO> createWorkHourFormat(@RequestBody @Valid WorkHourFormatCreateRequestDTO requestDTO) {
        log.info("创建工时模板 code={}, description={}, type={}, creator={}",
                requestDTO.getCode(), requestDTO.getDescription(), requestDTO.getType(), requestDTO.getCreator());

        return ControllerHelper.execute(() -> {
            WorkHourFormatEntity workHourFormatEntity = WorkHourFormatEntity.create(
                    new WorkHourCode(requestDTO.getCode()),
                    requestDTO.getDescription(),
                    WorkHourType.fromCode(requestDTO.getType()),
                    requestDTO.getCreator()
            );
            // 创建工时模板草稿
            workHourFormatEntity = workHourFormatCommandService.createWorkHourFormatDraft(
                    workHourFormatEntity,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            WorkHourFormatVO workHourFormatVO = toVOConverter.convertToWorkHourFormatVO(workHourFormatEntity);
            log.info("创建工时模板成功 code={}", requestDTO.getCode());

            return workHourFormatVO;
        }, "创建工时模板 code=" + requestDTO.getCode());
    }

    @RequestMapping(value = "batch_upload", method = RequestMethod.POST)
    @Override
    public Response<List<WorkHourFormatBatchUploadResultVO>> batchUploadWorkHourFormats(
            @RequestParam("file") MultipartFile file,
            @RequestParam("creator") String creator) {
        log.info("批量上传工时模板 fileName={}, creator={}", file.getOriginalFilename(), creator);

        return ControllerHelper.execute(() -> {
            // 验证文件
            TemplateFileUtil.validateTemplateFile(file);
            // 批量上传
            List<WorkHourFormatBatchUploadResultEntity> results =
                    workHourFormatCommandService.batchUploadWorkHourFormatDraft(file, creator);
            List<WorkHourFormatBatchUploadResultVO> resultVOs = results.stream()
                    .map(toVOConverter::convertToWorkHourFormatBatchUploadResultVO)
                    .collect(Collectors.toList());
            log.info("批量上传工时模板完成，成功: {}, 失败: {}",
                    results.stream().filter(WorkHourFormatBatchUploadResultEntity::getSuccess).count(),
                    results.stream().filter(r -> !r.getSuccess()).count());
            return resultVOs;
        }, "批量上传工时模板 fileName=" + file.getOriginalFilename());
    }

    @RequestMapping(value = "upload_template", method = RequestMethod.POST)
    @Override
    public Response<Boolean> uploadTemplate(@RequestParam("file") MultipartFile file) {
        log.info("上传工时模板批量上传模板 fileName={}, fileSize={}",
                file.getOriginalFilename(), file.getSize());

        return ControllerHelper.executeWithFailureData(() -> {
            // 验证文件
            TemplateFileUtil.validateTemplateFile(file);
            // 调用服务上传模板
            workHourFormatCommandService.uploadTemplate(file);
            log.info("工时模板批量上传模板上传成功");
            return true;
        }, "上传工时模板批量上传模板 fileName=" + file.getOriginalFilename(), false);
    }

    @RequestMapping(value = "download_template", method = RequestMethod.GET)
    @Override
    public ResponseEntity<byte[]> downloadTemplate() {
        try {
            log.info("下载工时模板批量上传模板");
            // 从MinIO获取模板文件
            byte[] templateData = workHourFormatQueryService.getWorkHourFormatTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            String filename = "工时模板批量上传模板.xlsx";
            String encodedFilename = UriUtils.encode(filename, StandardCharsets.UTF_8);
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename);
            headers.setContentLength(templateData.length);
            log.info("工时模板批量上传模板下载成功，文件大小: {} bytes", templateData.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(templateData);
        } catch (Exception e) {
            log.error("下载工时模板批量上传模板失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @RequestMapping(value = "update", method = RequestMethod.POST)
    @Override
    public Response<WorkHourFormatVO> updateWorkHourFormat(@RequestBody @Valid WorkHourFormatUpdateRequestDTO requestDTO) {
        log.info("更新工时模板 workHourFormatId={}", requestDTO.getWorkHourFormatId());

        return ControllerHelper.execute(() -> {
            WorkHourFormatEntity workHourFormatEntity = workHourFormatCommandService.updateWorkHourFormatWithDraft(
                    new WorkHourFormatId(requestDTO.getWorkHourFormatId()),
                    requestDTO.getCode(),
                    requestDTO.getDescription(),
                    requestDTO.getType(),
                    requestDTO.getStatus() != null ? Status.fromCode(requestDTO.getStatus()) : null,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            WorkHourFormatVO workHourFormatVO = toVOConverter.convertToWorkHourFormatVO(workHourFormatEntity);
            log.info("更新工时模板成功 workHourFormatId={}", requestDTO.getWorkHourFormatId());

            return workHourFormatVO;
        }, "更新工时模板 workHourFormatId=" + requestDTO.getWorkHourFormatId());
    }

    @RequestMapping(value = "query_page", method = RequestMethod.POST)
    @Override
    public Response<WorkHourFormatPageVO> queryWorkHourFormats(@RequestBody WorkHourFormatQueryRequestDTO requestDTO) {
        // 分页参数
        int pageNo = requestDTO.getPageNo() != null ? requestDTO.getPageNo() : 1;
        int pageSize = requestDTO.getPageSize() != null ? requestDTO.getPageSize() : 10;
        String statusStr = requestDTO.getStatus();
        String codeKeyword = requestDTO.getCodeKeyword();
        String type = requestDTO.getType();
        String description = requestDTO.getDescription();
        log.info("查询工时模板 description={}, codeKeyword={}, type={}, status={}, pageNo={}, pageSize={}",
                description, codeKeyword, type, statusStr, pageNo, pageSize);

        return ControllerHelper.execute(() -> {
            WorkHourFormatPage workHourFormatPage = workHourFormatQueryService.queryPage(
                    description,
                    codeKeyword,
                    type,
                    statusStr != null ? Status.fromCode(statusStr) : null,
                    pageNo,
                    pageSize
            );
            // 合并草稿
            List<WorkHourFormatEntity> mergedWorkHourFormatEntities =
                    workHourFormatDraftMerge.mergeList(workHourFormatPage.getRecords());
            List<WorkHourFormatVO> workHourFormatVOs = mergedWorkHourFormatEntities.stream()
                    .map(toVOConverter::convertToWorkHourFormatVO)
                    .collect(Collectors.toList());

            log.info("查询工时模板成功，数量={}", workHourFormatVOs.size());

            return WorkHourFormatPageVO.builder()
                    .pageNo(workHourFormatPage.getPageNo())
                    .pageSize(pageSize)
                    .total(workHourFormatPage.getTotal())
                    .records(workHourFormatVOs)
                    .build();
        }, "查询工时模板");
    }

    @RequestMapping(value = "detail", method = RequestMethod.POST)
    @Override
    public Response<WorkHourFormatVO> queryWorkHourFormatDetail(@RequestBody @Valid WorkHourFormatDetailQueryRequestDTO requestDTO) {
        Long workHourFormatId = requestDTO.getWorkHourFormatId();
        Boolean isDraft = requestDTO.getIsDraft() != null ? requestDTO.getIsDraft() : true;
        log.info("查询工时模板详情 workHourFormatId={}, isDraft={}", workHourFormatId, isDraft);

        return ControllerHelper.execute(() -> {
            // 查询正式数据
            WorkHourFormatEntity workHourFormatEntity = workHourFormatQueryService.queryById(
                    new WorkHourFormatId(workHourFormatId)
            );
            if (workHourFormatEntity == null) {
                throw new AppException(ResponseCode.WORK_HOUR_FORMAT_NOT_FOUND_ERROR);
            }
            // 合并草稿结果
            if (isDraft) {
                workHourFormatEntity = workHourFormatDraftMerge.merge(workHourFormatEntity);
            }
            WorkHourFormatVO workHourFormatVO = toVOConverter.convertToWorkHourFormatVO(workHourFormatEntity);
            log.info("查询工时模板详情成功 workHourFormatId={}, isDraft={}", workHourFormatId, isDraft);

            return workHourFormatVO;
        }, "查询工时模板详情 id=" + workHourFormatId);
    }

    @RequestMapping(value = "query_draft", method = RequestMethod.POST)
    @Override
    public Response<WorkHourFormatDraftPageVO> queryWorkHourFormatDraft(@RequestBody EditDraftQueryRequestDTO requestDTO) {
        return DraftQueryHelper.queryDraftWithCustomPageVO(
                requestDTO,
                editDraftService,
                toVOConverter::convertToWorkHourFormatDraftVO,
                (draftVOs, total, pageNo, pageSize, totalPages) ->
                        WorkHourFormatDraftPageVO.builder()
                                .workHourFormatDrafts(draftVOs)
                                .total(total)
                                .pageNo(pageNo)
                                .pageSize(pageSize)
                                .totalPages(totalPages)
                                .build(),
                "工时模板"
        );
    }

    @RequestMapping(value = "enable", method = RequestMethod.POST)
    @Override
    public Response<Boolean> enableWorkHourFormat(@RequestParam("workHourFormatId") Long workHourFormatId) {
        log.info("启用工时模板 workHourFormatId={}", workHourFormatId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = workHourFormatCommandService.enableWorkHourFormatWithDraft(
                    new WorkHourFormatId(workHourFormatId)
            );
            log.info("启用工时模板成功 workHourFormatId={}", workHourFormatId);
            return result;
        }, "启用工时模板 id=" + workHourFormatId, false);
    }

    @RequestMapping(value = "disable", method = RequestMethod.POST)
    @Override
    public Response<Boolean> disableWorkHourFormat(@RequestParam("workHourFormatId") Long workHourFormatId) {
        log.info("禁用工时模板 workHourFormatId={}", workHourFormatId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = workHourFormatCommandService.disableWorkHourFormatWithDraft(
                    new WorkHourFormatId(workHourFormatId)
            );
            log.info("禁用工时模板成功 workHourFormatId={}", workHourFormatId);
            return result;
        }, "禁用工时模板 id=" + workHourFormatId, false);
    }

    @RequestMapping(value = "delete", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteWorkHourFormat(@RequestParam("workHourFormatId") Long workHourFormatId) {
        log.info("删除工时模板 workHourFormatId={}", workHourFormatId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = workHourFormatCommandService.deleteWorkHourFormatWithDraft(
                    new WorkHourFormatId(workHourFormatId)
            );
            log.info("删除工时模板成功 workHourFormatId={}", workHourFormatId);
            return result;
        }, "删除工时模板 id=" + workHourFormatId, false);
    }

}
