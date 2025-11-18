package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IUsageService;
import cn.cug.sxy.api.dto.UsageCreateRequestDTO;
import cn.cug.sxy.api.dto.UsageUpdateRequestDTO;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;
import cn.cug.sxy.domain.usage.model.aggregate.UsageAggregate;
import cn.cug.sxy.domain.usage.model.entity.UsageDetailEntity;
import cn.cug.sxy.domain.usage.model.entity.UsageEntity;
import cn.cug.sxy.domain.usage.model.valobj.UsageConfigCombinationSpec;
import cn.cug.sxy.domain.usage.model.valobj.UsageCreationAggregate;
import cn.cug.sxy.domain.usage.model.valobj.UsageId;
import cn.cug.sxy.domain.usage.service.IUsageManagementService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.types.exception.AppException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/8/6 18:51
 * @Description 用法服务
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/usage/")
public class UsageController implements IUsageService {

    private final IUsageManagementService usageManagementService;

    public UsageController(IUsageManagementService usageManagementService) {
        this.usageManagementService = usageManagementService;
    }

    @RequestMapping(value = "create_usage", method = RequestMethod.POST)
    @Override
    public Response<UsageCreationVO> createUsage(@ModelAttribute @Valid UsageCreateRequestDTO requestDTO) {
        Long instanceId = requestDTO.getInstanceId();
        String usageName = requestDTO.getUsageName();
        String creator = requestDTO.getCreator();
        log.info("创建用法 instanceId={}, usageName={}, creator={}", instanceId, usageName, creator);

        return ControllerHelper.execute(() -> {
            // 转换配置组合规格说明
            List<UsageConfigCombinationSpec> combinationSpecs = null;
            if (requestDTO.getCombinations() != null && !requestDTO.getCombinations().isEmpty()) {
                combinationSpecs = requestDTO.getCombinations().stream()
                        .map(ToVOConverter::convertToCombinationSpec)
                        .collect(Collectors.toList());
            }
            UsageCreationAggregate usageCreationAggregate = usageManagementService.createUsage(
                    instanceId,
                    requestDTO.getParentGroupNodeId(),
                    usageName,
                    requestDTO.getExplodedViewFile(),
                    requestDTO.getBizId(),
                    requestDTO.getSortOrder(),
                    creator,
                    combinationSpecs
            );
            log.info("创建用法成功 instanceId={}, usageId={} usageName={}, creator={}",
                    instanceId, usageCreationAggregate.getUsage().getId().getId(), usageName, creator);
            // 转换VO
            UsageCreationVO vo = ToVOConverter.convertToCreationVO(usageCreationAggregate);
            return vo;
        }, "创建用法 instanceId=" + instanceId);
    }

    @RequestMapping(value = "query_usages", method = RequestMethod.GET)
    @Override
    public Response<List<UsageBaseVO>> queryUsages(@RequestParam Long groupNodeId) {
        log.info("查询可用用法列表 groupNodeId={}", groupNodeId);

        return ControllerHelper.execute(() -> {
            if (groupNodeId == null) {
                throw new AppException("分组节点ID不能为空");
            }
            List<UsageEntity> usageEntities = usageManagementService.findUsagesByGroup(groupNodeId);
            List<UsageBaseVO> usages = usageEntities.stream()
                    .map(ToVOConverter::convertToUsageBaseVO)
                    .collect(Collectors.toList());
            log.info("查询可用用法列表成功 groupNodeId={}, resultSize={}", groupNodeId, usages.size());
            return usages;
        }, "查询可用用法列表 groupNodeId=" + groupNodeId);
    }

    @RequestMapping(value = "query_all_usages", method = RequestMethod.GET)
    @Override
    public Response<List<UsageBaseVO>> queryAllUsages(@RequestParam Long groupNodeId) {
        log.info("查询用法列表（所有状态） groupNodeId={}", groupNodeId);

        return ControllerHelper.execute(() -> {
            if (groupNodeId == null) {
                throw new AppException("分组节点ID不能为空");
            }
            List<UsageEntity> usageEntities = usageManagementService.findAllUsagesByGroup(groupNodeId);
            List<UsageBaseVO> usages = usageEntities.stream()
                    .map(ToVOConverter::convertToUsageBaseVO)
                    .collect(Collectors.toList());
            log.info("查询用法列表（所有状态）成功 groupNodeId={}, resultSize={}", groupNodeId, usages.size());
            return usages;
        }, "查询所有状态用法列表 groupNodeId=" + groupNodeId);
    }

    @RequestMapping(value = "get_usage_detail", method = RequestMethod.GET)
    @Override
    public Response<UsageDetailVO> getUsageDetail(@RequestParam Long usageId) {
        log.info("查询用法详情 usageId={}", usageId);

        return ControllerHelper.execute(() -> {
            if (usageId == null) {
                throw new AppException("用法ID不能为空");
            }
            UsageDetailEntity usageDetailEntity = usageManagementService.findUsageDetail(new UsageId(usageId));
            UsageDetailVO usageDetailVO = ToVOConverter.convertToUsageDetailVO(usageDetailEntity);
            log.info("查询用法详情成功 usageId={}", usageId);
            return usageDetailVO;
        }, "查询用法详情 usageId=" + usageId);
    }

    @RequestMapping(value = "update_usage", method = RequestMethod.POST, consumes = org.springframework.http.MediaType.MULTIPART_FORM_DATA_VALUE)
    @Override
    public Response<UsageBaseVO> updateUsage(@ModelAttribute @Valid UsageUpdateRequestDTO requestDTO) {
        Long usageId = requestDTO.getUsageId();
        log.info("更新用法信息 usageId={}", usageId);

        return ControllerHelper.execute(() -> {
            if (usageId == null) {
                throw new AppException("用法ID不能为空");
            }
            UsageAggregate usageAggregate = usageManagementService.updateUsage(
                    new UsageId(usageId),
                    requestDTO.getUsageName(),
                    requestDTO.getExplodedViewFile(),
                    requestDTO.getCombinations() != null ? requestDTO.getCombinations().stream()
                            .map(ToVOConverter::convertToCombinationSpec)
                            .collect(Collectors.toList()) : null
            );
            UsageBaseVO vo = ToVOConverter.convertToUsageBaseVO(usageAggregate.getUsage());
            log.info("更新用法信息成功 usageId={}", usageId);
            return vo;
        }, "更新用法信息 usageId=" + usageId);
    }

    @RequestMapping(value = "delete_combination", method = RequestMethod.POST)
    public Response<Boolean> deleteCombination(@RequestParam Long combinationId) {
        log.info("删除配置组合 combinationId={}", combinationId);

        return ControllerHelper.executeWithFailureData(() -> {
            if (combinationId == null) {
                throw new AppException("配置组合ID不能为空");
            }
            boolean deleted = usageManagementService.deleteCombination(combinationId);
            log.info("删除配置组合成功 combinationId={}, deleted={}", combinationId, deleted);
            return deleted;
        }, "删除配置组合 combinationId=" + combinationId, false);
    }

    @RequestMapping(value = "delete_usage", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteUsage(@RequestParam Long usageId) {
        log.info("删除用法 usageId={}", usageId);

        return ControllerHelper.executeWithFailureData(() -> {
            if (usageId == null) {
                throw new AppException("用法ID不能为空");
            }
            boolean deleted = usageManagementService.deleteUsage(new UsageId(usageId));
            log.info("删除用法成功 usageId={}, deleted={}", usageId, deleted);
            return deleted;
        }, "删除用法 usageId=" + usageId, false);
    }

    @RequestMapping(value = "restore_usage", method = RequestMethod.POST)
    @Override
    public Response<Boolean> restoreUsage(@RequestParam Long usageId) {
        log.info("恢复用法 usageId={}", usageId);

        return ControllerHelper.executeWithFailureData(() -> {
            if (usageId == null) {
                throw new AppException("用法ID不能为空");
            }
            boolean restored = usageManagementService.restoreUsage(new UsageId(usageId));
            log.info("恢复用法成功 usageId={} restored={}", usageId, restored);
            return restored;
        }, "恢复用法 usageId=" + usageId, false);
    }

}
