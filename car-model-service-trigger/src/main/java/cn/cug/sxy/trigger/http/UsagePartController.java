package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IUsagePartService;
import cn.cug.sxy.api.dto.ClearPartsRequestDTO;
import cn.cug.sxy.api.dto.UnBindPartRequestDTO;
import cn.cug.sxy.api.dto.UsageBindPartRequestDTO;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.UsageBindPartResultVO;
import cn.cug.sxy.api.vo.UsagePartVO;
import cn.cug.sxy.domain.part.model.entity.UsageBindPartResultEntity;
import cn.cug.sxy.domain.part.model.valobj.PartId;
import cn.cug.sxy.domain.part.service.IPartUsageManageService;
import cn.cug.sxy.domain.usage.model.entity.UsagePartEntity;
import cn.cug.sxy.domain.usage.model.valobj.UsageId;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.types.utils.TemplateFileUtil;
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
 * @Date 2025/9/5 10:56
 * @Description
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/usage_part/")
public class UsagePartController implements IUsagePartService {

    private final IPartUsageManageService partUsageManageService;
    private final ToVOConverter toVOConverter;

    public UsagePartController(IPartUsageManageService partUsageManageService, ToVOConverter toVOConverter) {
        this.partUsageManageService = partUsageManageService;
        this.toVOConverter = toVOConverter;
    }

    @RequestMapping(value = "bind", method = RequestMethod.POST)
    @Override
    public Response<UsagePartVO> bindPart(@RequestBody UsageBindPartRequestDTO requestDTO) {
        Long usageId = requestDTO.getUsageId();
        Long partId = requestDTO.getPartId();
        Integer count = requestDTO.getCount();
        log.info("绑定备件到用法 usageId={}, partId={}, count={}",
                usageId, partId, count);

        return ControllerHelper.execute(() -> {
            UsagePartEntity entity = partUsageManageService.bindPart(
                    new UsageId(usageId),
                    new PartId(partId),
                    count
            );
            UsagePartVO vo = toVOConverter.convertToUsagePartVO(entity);
            log.info("绑定备件到用法成功 usageId={}, partId={}", usageId, partId);
            return vo;
        }, "绑定备件到用法 usageId=" + usageId + " partId=" + partId);
    }

    @RequestMapping(value = "unbind", method = RequestMethod.POST)
    @Override
    public Response<Boolean> unbindPart(@RequestBody UnBindPartRequestDTO requestDTO) {
        Long usageId = requestDTO.getUsageId();
        Long partId = requestDTO.getPartId();
        log.info("解绑备件 usageId={}, partId={}", usageId, partId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = partUsageManageService.unbindPart(
                    new UsageId(usageId),
                    new PartId(partId)
            );
            log.info("解绑备件成功 usageId={}, partId={}", usageId, partId);
            return result;
        }, "解绑备件 usageId=" + usageId + " partId=" + partId, false);
    }

    @RequestMapping(value = "clear", method = RequestMethod.POST)
    @Override
    public Response<Boolean> clearParts(@RequestBody ClearPartsRequestDTO requestDTO) {
        Long usageId = requestDTO.getUsageId();
        log.info("清空用法关联的所有备件 usageId={}", usageId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = partUsageManageService.clearParts(new UsageId(usageId));
            log.info("清空用法关联的所有备件成功 usageId={}", usageId);
            return result;
        }, "清空用法关联的所有备件 usageId=" + usageId, false);
    }

    @RequestMapping(value = "list", method = RequestMethod.GET)
    @Override
    public Response<List<UsagePartVO>> getPartsByUsageId(@RequestParam Long usageId) {
        log.info("查询用法关联的所有备件 usageId={}", usageId);

        return ControllerHelper.execute(() -> {
            List<UsagePartEntity> entities = partUsageManageService.getPartsByUsageId(new UsageId(usageId));
            List<UsagePartVO> vos = entities.stream()
                    .map(toVOConverter::convertToUsagePartVO)
                    .collect(Collectors.toList());
            log.info("查询用法关联的所有备件成功 usageId={}, 数量={}", usageId, vos.size());
            return vos;
        }, "查询用法关联的所有备件 usageId=" + usageId);
    }

    @RequestMapping(value = "batch_upload", method = RequestMethod.POST)
    @Override
    public Response<List<UsageBindPartResultVO>> batchUpload(@RequestParam("usageId") Long usageId, @RequestParam("file") MultipartFile file) {
        log.info("批量上传备件 usageId={}, fileName={}, fileSize={}",
                usageId, file.getOriginalFilename(), file.getSize());

        return ControllerHelper.execute(() -> {
            // 验证文件
            TemplateFileUtil.validateTemplateFile(file);
            // 调用服务处理批量上传
            List<UsageBindPartResultEntity> results = partUsageManageService.batchUpload(
                    new UsageId(usageId), file);
            log.info("批量上传备件成功 usageId={}, 处理记录数={}", usageId, results.size());
            return results.stream()
                    .map(toVOConverter::convertToUsageBindPartResultVO)
                    .collect(Collectors.toList());
        }, "批量上传备件 usageId=" + usageId);
    }

    @RequestMapping(value = "upload_template", method = RequestMethod.POST)
    @Override
    public Response<String> uploadTemplate(@RequestParam("file") MultipartFile file) {
        log.info("上传用法备件关联模板 fileName={}, fileSize={}",
                file.getOriginalFilename(), file.getSize());

        return ControllerHelper.execute(() -> {
            // 验证文件
            TemplateFileUtil.validateTemplateFile(file);
            // 调用服务上传模板
            partUsageManageService.uploadTemplate(file);
            log.info("用法备件关联模板上传成功");
            return null;
        }, "上传用法备件关联模板");
    }

    @RequestMapping(value = "download_template", method = RequestMethod.GET)
    @Override
    public ResponseEntity<byte[]> downloadTemplate() {
        try {
            log.info("下载用法备件关联模板");
            // 从MinIO获取模板文件
            byte[] templateData = partUsageManageService.getTemplate();
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
            String filename = "用法备件关联模板.xlsx";
            String encodedFilename = UriUtils.encode(filename, StandardCharsets.UTF_8);
            headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedFilename);
            headers.setContentLength(templateData.length);
            log.info("用法备件关联模板下载成功，文件大小: {} bytes", templateData.length);

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(templateData);
        } catch (Exception e) {
            log.error("下载用法备件关联模板失败", e);

            return ResponseEntity.internalServerError().build();
        }
    }

}