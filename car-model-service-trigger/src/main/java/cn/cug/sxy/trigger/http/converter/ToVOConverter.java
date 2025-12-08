package cn.cug.sxy.trigger.http.converter;

import cn.cug.sxy.api.dto.UsageCreateRequestDTO;
import cn.cug.sxy.api.dto.UsageUpdateRequestDTO;
import cn.cug.sxy.api.vo.*;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.model.valobj.AcquireResult;
import cn.cug.sxy.domain.file.model.valobj.FileUploadStatus;
import cn.cug.sxy.domain.file.service.IFileUploadManager;
import cn.cug.sxy.domain.part.model.entity.PartBindHourResultEntity;
import cn.cug.sxy.domain.part.model.entity.PartEntity;
import cn.cug.sxy.domain.part.model.entity.UsageBindPartResultEntity;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.service.ICarSeriesQueryService;
import cn.cug.sxy.domain.structure.model.entity.StructureInstanceNodeEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateNodeEntity;
import cn.cug.sxy.domain.system.model.entity.SystemCategoryEntity;
import cn.cug.sxy.domain.system.model.entity.SystemGroupEntity;
import cn.cug.sxy.domain.system.service.ISystemCategoryService;
import cn.cug.sxy.domain.usage.model.entity.*;
import cn.cug.sxy.domain.usage.model.valobj.ConfigItemId;
import cn.cug.sxy.domain.usage.model.valobj.UsageConfigCombinationSpec;
import cn.cug.sxy.domain.usage.model.valobj.UsageCreationAggregate;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/9/4 11:31
 * @Description VO转换器
 * @Author jerryhotton
 */

@Component
public class ToVOConverter {

    private final ISystemCategoryService systemCategoryService;
    private final ICarSeriesQueryService carSeriesQueryService;
    private final IFileUploadManager fileUploadManager;

    public ToVOConverter(
            ISystemCategoryService systemCategoryService,
            ICarSeriesQueryService carSeriesQueryService,
            IFileUploadManager fileUploadManager) {
        this.systemCategoryService = systemCategoryService;
        this.carSeriesQueryService = carSeriesQueryService;
        this.fileUploadManager = fileUploadManager;
    }

    /**
     * 转换车系实体为VO
     */
    public CarSeriesVO convertToCarSeriesVO(CarSeriesEntity entity) {
        return CarSeriesVO.builder()
                .seriesId(entity.getId() == null ? null : entity.getId().getId())
                .seriesCode(entity.getSeriesCode().getCode())
                .brand(entity.getBrand().getName())
                .seriesName(entity.getSeriesName())
                .description(entity.getDescription())
                .build();
    }

    /**
     * 转换车型实体为VO
     */
    public CarModelVO convertToCarModelVO(CarModelEntity entity) {
        CarModelVO carModelVO = CarModelVO.builder()
                .modelId(entity.getId().getId())
                .modelCode(entity.getModelCode().getCode())
                .modelName(entity.getModelName())
                .powerTypeCode(entity.getPowerType().getCode())
                .powerTypeDesc(entity.getPowerType().getInfo())
                .statusCode(entity.getStatus().getCode())
                .statusDesc(entity.getStatus().getInfo())
                .seriesId(entity.getSeriesId().getId())
                .iconPath(entity.getIconPath())
                .description(entity.getDescription())
                .bizId(entity.getBizId())
                .build();
        // 获取车系信息
        CarSeriesEntity seriesEntity = carSeriesQueryService.getById(entity.getSeriesId());
        if (seriesEntity != null) {
            carModelVO.setBrand(seriesEntity.getBrand().getName());
            carModelVO.setSeriesName(seriesEntity.getSeriesName());
        }
        // 设置文件上传任务状态
        if (entity.getIconPath() == null) {
            FileUploadStatus taskStatus = fileUploadManager.getUploadTaskStatus(entity.getBizId());
            carModelVO.setFileStatusCode(taskStatus.getCode());
            carModelVO.setFileStatusDesc(taskStatus.getInfo());
        } else {
            carModelVO.setFileStatusCode(FileUploadStatus.UPLOAD_SUCCESS.getCode());
            carModelVO.setFileStatusDesc(FileUploadStatus.UPLOAD_SUCCESS.getInfo());
        }

        return carModelVO;
    }

    /**
     * 将批量绑定结果实体转换为VO
     */
    public PartBindHourResultVO convertToPartBindHourResultVO(PartBindHourResultEntity entity) {
        if (entity == null) {
            return null;
        }

        return PartBindHourResultVO.builder()
                .rowNumber(entity.getRowNumber())
                .partCode(entity.getPartCode())
                .success(entity.getSuccess())
                .errorMessage(entity.getErrorMessage())
                .workHourCode(entity.getWorkHourCode())
                .build();
    }

    /**
     * 将备件实体转换为VO
     */
    public PartVO convertToPartVO(PartEntity entity) {
        if (entity == null) {
            return null;
        }

        return PartVO.builder()
                .id(entity.getId() != null ? entity.getId().getId() : null)
                .partCode(entity.getCode() != null ? entity.getCode().getCode() : null)
                .partName(entity.getName())
                .status(entity.getStatus() != null ? entity.getStatus().getCode() : null)
                .creator(entity.getCreator())
                .remark(entity.getRemark())
                .build();
    }

    /**
     * 将备件实体列表转换为VO列表
     */
    public List<PartVO> convertToPartVOList(List<PartEntity> entities) {
        if (entities == null) {
            return List.of();
        }

        return entities.stream()
                .map(this::convertToPartVO)
                .collect(Collectors.toList());
    }

    /**
     * 转换工时实体为VO
     */
    public WorkHourVO convertToWorkHourVO(WorkHourEntity entity) {
        if (entity == null) {
            return null;
        }

        return WorkHourVO.builder()
                .id(entity.getId() != null ? entity.getId().getId() : null)
                .parentId(entity.getParentId() != null ? entity.getParentId().getId() : null)
                .code(entity.getCode() != null ? entity.getCode().getCode() : null)
                .usageId(entity.getUsageId())
                .description(entity.getDescription())
                .standardHours(entity.getStandardHours())
                .type(entity.getType() != null ? entity.getType().getCode() : null)
                .typeDescription(entity.getType() != null ? entity.getType().getDescription() : null)
                .stepOrder(entity.getStepOrder())
                .status(entity.getStatus() != null ? entity.getStatus().getCode() : null)
                .creator(entity.getCreator())
                .isMainWorkHour(entity.isMainWorkHour())
                .isSubWorkHour(entity.isSubWorkHour())
                .build();
    }

    /**
     * 转换工时实体为VO
     */
    public WorkHourTreeVO convertToWorkHourTreeVO(WorkHourEntity entity) {
        if (entity == null) {
            return null;
        }
        WorkHourTreeVO workHourTreeVO = new WorkHourTreeVO();
        WorkHourVO workHourVO = convertToWorkHourVO(entity);
        workHourTreeVO.setWorkHourVO(workHourVO);
        // 递归转换子工时
        if (entity.getChildren() != null && !entity.getChildren().isEmpty()) {
            List<WorkHourVO> childrenVOs = entity.getChildren().stream()
                    .map(this::convertToWorkHourVO)
                    .collect(Collectors.toList());
            workHourTreeVO.setChildren(childrenVOs);
        }

        return workHourTreeVO;
    }

    /**
     * 转换批量上传结果实体为VO
     */
    public WorkHourBatchUploadResultVO convertToWorkHourBatchUploadResultVO(WorkHourBatchUploadResultEntity entity) {
        if (entity == null) {
            return null;
        }

        return WorkHourBatchUploadResultVO.builder()
                .rowNumber(entity.getRowNumber())
                .code(entity.getCode())
                .description(entity.getDescription())
                .standardHours(entity.getStandardHours())
                .stepOrder(entity.getStepOrder())
                .success(entity.getSuccess())
                .errorMessage(entity.getErrorMessage())
                .workHourId(entity.getWorkHourId())
                .build();
    }

    /**
     * 转换工时模板实体为VO
     */
    public WorkHourFormatVO convertToWorkHourFormatVO(cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity entity) {
        if (entity == null) {
            return null;
        }

        return WorkHourFormatVO.builder()
                .id(entity.getId() != null ? entity.getId().getId() : null)
                .code(entity.getCode() != null ? entity.getCode().getCode() : null)
                .description(entity.getDescription())
                .type(entity.getType() != null ? entity.getType().getCode() : null)
                .status(entity.getStatus() != null ? entity.getStatus().getCode() : null)
                .creator(entity.getCreator())
                .createdTime(entity.getCreatedTime())
                .updatedTime(entity.getUpdatedTime())
                .build();
    }

    /**
     * 转换工时模板批量上传结果实体为VO
     */
    public WorkHourFormatBatchUploadResultVO convertToWorkHourFormatBatchUploadResultVO(cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatBatchUploadResultEntity entity) {
        if (entity == null) {
            return null;
        }

        return WorkHourFormatBatchUploadResultVO.builder()
                .rowNumber(entity.getRowNumber())
                .code(entity.getCode())
                .description(entity.getDescription())
                .type(entity.getType())
                .success(entity.getSuccess())
                .errorMessage(entity.getErrorMessage())
                .build();
    }

    /**
     * 转换用法备件关联实体为VO
     */
    public UsagePartVO convertToUsagePartVO(UsagePartEntity entity) {
        if (entity == null) {
            return null;
        }

        return UsagePartVO.builder()
                .usageId(entity.getUsageId() != null ? entity.getUsageId().getId() : null)
                .partId(entity.getPartId() != null ? entity.getPartId().getId() : null)
                .partCode(entity.getPartCode())
                .partName(entity.getPartName())
                .count(entity.getCount())
                .build();
    }

    /**
     * 转换用法备件关联实体列表为VO列表
     */
    public List<UsagePartVO> convertToUsagePartVOList(List<UsagePartEntity> entities) {
        if (entities == null) {
            return List.of();
        }

        return entities.stream()
                .map(this::convertToUsagePartVO)
                .collect(Collectors.toList());
    }

    /**
     * 转换用法备件批量上传结果实体为VO
     */
    public UsageBindPartResultVO convertToUsageBindPartResultVO(UsageBindPartResultEntity entity) {
        if (entity == null) {
            return null;
        }

        return UsageBindPartResultVO.builder()
                .rowNumber(entity.getRowNumber())
                .partCode(entity.getPartCode())
                .count(entity.getCount())
                .success(entity.getSuccess())
                .errorMessage(entity.getErrorMessage())
                .partId(entity.getPartId())
                .usageId(entity.getUsageId())
                .build();
    }

    /**
     * 转换系统大类实体为VO
     */
    public SystemCategoryVO convertToCategoryVO(SystemCategoryEntity entity) {
        if (entity == null) {
            return null;
        }
        SystemCategoryVO vo = new SystemCategoryVO();
        vo.setId(entity.getCategoryId().getId());
        vo.setCategoryCode(entity.getCategoryCode().getCode());
        vo.setCategoryName(entity.getCategoryName());
        vo.setCategoryNameEn(entity.getCategoryNameEn());
        vo.setSortOrder(entity.getSortOrder());
        vo.setStatus(entity.getStatus().name());
        vo.setCreator(entity.getCreator());

        return vo;
    }

    /**
     * 转换系统分组实体为VO
     */
    public SystemGroupVO convertToGroupVO(SystemGroupEntity entity) {
        if (entity == null) {
            return null;
        }
        // 查询所属大类信息
        SystemCategoryEntity categoryEntity = null;
        if (entity.getCategoryId() != null) {
            categoryEntity = systemCategoryService.findById(entity.getCategoryId());
        }
        SystemGroupVO vo = new SystemGroupVO();
        vo.setId(entity.getGroupId().getId());
        vo.setCategoryId(entity.getCategoryId().getId());
        vo.setGroupCode(entity.getGroupCode().getCode());
        vo.setGroupName(entity.getGroupName());
        vo.setGroupNameEn(entity.getGroupNameEn());
        vo.setSortOrder(entity.getSortOrder());
        vo.setStatus(entity.getStatus().name());
        vo.setCreator(entity.getCreator());
        // 设置大类相关信息
        if (categoryEntity != null) {
            vo.setCategoryCode(categoryEntity.getCategoryCode().getCode());
            vo.setCategoryName(categoryEntity.getCategoryName());
        }

        return vo;
    }

    /**
     * 转换预占编辑锁结果实体为VO
     */
    public AcquireResultVO convertToAcquireResultVO(AcquireResult acquireResult) {
        if (acquireResult == null) {
            return null;
        }

        return AcquireResultVO.builder()
                .success(acquireResult.isSuccess())
                .sessionId(acquireResult.getSessionId())
                .lockHolder(acquireResult.getLockHolder())
                .lockedHolderDisplayName(acquireResult.getLockedHolderDisplayName())
                .expireTime(acquireResult.getExpireTime())
                .build();
    }

    public WorkHourDraftVO convertToWorkHourDraftVO(EditDraftEntity draftEntity) {
        if (draftEntity == null) {
            return null;
        }

        return WorkHourDraftVO.builder()
                .id(draftEntity.getId())
                .workHourVO(convertToWorkHourVO(JSON.parseObject(draftEntity.getNewContent(), new TypeReference<WorkHourEntity>() {
                }.getType())))
                .build();
    }

    /**
     * 转换工时模板草稿实体为VO
     */
    public WorkHourFormatDraftVO convertToWorkHourFormatDraftVO(EditDraftEntity draftEntity) {
        if (draftEntity == null) {
            return null;
        }

        return WorkHourFormatDraftVO.builder()
                .id(draftEntity.getId())
                .workHourFormatVO(convertToWorkHourFormatVO(JSON.parseObject(draftEntity.getNewContent(), new TypeReference<WorkHourFormatEntity>() {
                }.getType())))
                .build();
    }

    /**
     * 转换车系草稿实体为VO
     */
    public CarSeriesDraftVO convertToCarSeriesDraftVO(EditDraftEntity draftEntity) {
        if (draftEntity == null) {
            return null;
        }

        return CarSeriesDraftVO.builder()
                .id(draftEntity.getId())
                .carSeriesVO(convertToCarSeriesVO(JSON.parseObject(draftEntity.getNewContent(), new TypeReference<CarSeriesEntity>() {
                }.getType())))
                .build();
    }

    /**
     * 转换车系草稿实体为VO
     */
    public CarModelDraftVO convertToCarModeDraftVO(EditDraftEntity draftEntity) {
        if (draftEntity == null) {
            return null;
        }

        return CarModelDraftVO.builder()
                .id(draftEntity.getId())
                .carModel(convertToCarModelVO(JSON.parseObject(draftEntity.getNewContent(), new TypeReference<CarModelEntity>() {
                }.getType())))
                .build();
    }

    /**
     * 转换用法实体为基础VO
     */
    public static UsageBaseVO convertToUsageBaseVO(UsageEntity usage) {
        UsageBaseVO vo = new UsageBaseVO();
        vo.setId(usage.getId().getId());
        vo.setUsageName(usage.getUsageName());
        vo.setExplodedViewImg(usage.getExplodedViewImg());
        vo.setStatus(usage.getStatus().name());
        vo.setCreatedTime(usage.getCreatedTime());
        vo.setUpdatedTime(usage.getUpdatedTime());

        return vo;
    }

    /**
     * 转换DTO为配置组合规格说明
     */
    public static UsageConfigCombinationSpec convertToCombinationSpec(UsageCreateRequestDTO.CombinationCreateDTO dto) {
        List<ConfigItemId> configItemIds = dto.getConfigItemIds().stream()
                .map(ConfigItemId::new)
                .collect(Collectors.toList());


        return new UsageConfigCombinationSpec(null, dto.getCombinationName(), configItemIds);
    }

    /**
     * 转换DTO为配置组合规格说明
     */
    public static UsageConfigCombinationSpec convertToCombinationSpec(UsageUpdateRequestDTO.CombinationUpdateDTO dto) {
        List<ConfigItemId> configItemIds = dto.getConfigItemIds().stream()
                .map(ConfigItemId::new)
                .collect(Collectors.toList());

        return new UsageConfigCombinationSpec(dto.getCombinationId(), dto.getCombinationName(), configItemIds);
    }

    /**
     * 转换配置组合实体为组合信息VO
     */
    public static UsageCreationVO.CombinationInfo convertToCombinationInfo(UsageConfigCombinationEntity combination) {
        UsageCreationVO.CombinationInfo info = new UsageCreationVO.CombinationInfo();
        info.setId(combination.getId().getId());
        info.setCombinationName(combination.getCombinationName());
        info.setConfigItemCount(combination.getConfigItemIds() != null ? combination.getConfigItemIds().size() : 0);
        info.setCreatedTime(combination.getCreatedTime());
        return info;
    }

    /**
     * 转换用法创建结果为VO
     */
    public static UsageCreationVO convertToCreationVO(UsageCreationAggregate usageCreationAggregate) {
        UsageCreationVO vo = new UsageCreationVO();
        // 转换用法信息
        UsageCreationVO.UsageInfo usageInfo = new UsageCreationVO.UsageInfo();
        UsageEntity usage = usageCreationAggregate.getUsage();
        usageInfo.setId(usage.getId().getId());
        usageInfo.setUsageName(usage.getUsageName());
        usageInfo.setExplodedViewImg(usage.getExplodedViewImg());
        usageInfo.setStatus(usage.getStatus().name());
        usageInfo.setStatusDesc(usage.getStatus().name().equals("ENABLED") ? "启用" : "禁用");
        usageInfo.setCreator(usage.getCreator());
        usageInfo.setCreatedTime(usage.getCreatedTime());
        usageInfo.setUpdatedTime(usage.getUpdatedTime());
        vo.setUsage(usageInfo);
        // 转换配置组合信息
        if (usageCreationAggregate.getCombinations() != null && !usageCreationAggregate.getCombinations().isEmpty()) {
            List<UsageCreationVO.CombinationInfo> combinationInfos = usageCreationAggregate.getCombinations().stream()
                    .map(ToVOConverter::convertToCombinationInfo)
                    .collect(Collectors.toList());
            vo.setCombinations(combinationInfos);
        }
        // 转换实例节点信息
        StructureInstanceNodeEntity instanceNode = usageCreationAggregate.getInstanceNode();
        InstanceNodeVO nodeVO = new InstanceNodeVO();
        nodeVO.setId(instanceNode.getId().getId());
        nodeVO.setInstanceId(instanceNode.getInstanceId().getId());
        nodeVO.setParentId(instanceNode.getParentId() != null ? instanceNode.getParentId().getId() : null);
        nodeVO.setNodeCode(instanceNode.getNodeCode());
        nodeVO.setNodeName(instanceNode.getNodeName());
        nodeVO.setNodeNameEn(instanceNode.getNodeNameEn());
        nodeVO.setNodeType(instanceNode.getNodeType().name());
        nodeVO.setUsageId(instanceNode.getUsageId());
        nodeVO.setSortOrder(instanceNode.getSortOrder());
        nodeVO.setNodePath(instanceNode.getNodePath());
        nodeVO.setNodeLevel(instanceNode.getNodeLevel());
        nodeVO.setStatus(instanceNode.getStatus().name());
        nodeVO.setCreator(instanceNode.getCreator());
        nodeVO.setCreatedTime(instanceNode.getCreatedTime());
        nodeVO.setUpdatedTime(instanceNode.getUpdatedTime());
        vo.setInstanceNode(nodeVO);

        return vo;
    }

    /**
     * 转换用法详情为VO
     */
    public static UsageDetailVO convertToUsageDetailVO(UsageDetailEntity usageDetailEntity) {
        UsageDetailVO vo = new UsageDetailVO();
        List<UsageDetailVO.CombinationDetail> combinationDetails = usageDetailEntity.getConfigCombinations().stream()
                .map(combination -> {
                    UsageDetailVO.CombinationDetail detail = new UsageDetailVO.CombinationDetail();
                    detail.setId(combination.getId().getId());
                    detail.setCombinationName(combination.getCombinationName());
                    detail.setConfigItems(combination.getConfigItemDetails().stream()
                            .map(ToVOConverter::convertToItemVO)
                            .collect(Collectors.toList()));
                    return detail;
                }).collect(Collectors.toList());
        vo.setCombinations(combinationDetails);
        vo.setUsage(ToVOConverter.convertToUsageBaseVO(usageDetailEntity.getUsage()));

        return vo;
    }

    /**
     * /**
     * 转换配置类别实体为VO
     */
    public static ConfigCategoryVO convertToCategoryVO(ConfigCategoryEntity category) {
        ConfigCategoryVO vo = new ConfigCategoryVO();
        vo.setId(category.getId().getId());
        vo.setCategoryCode(category.getCategoryCode());
        vo.setCategoryName(category.getCategoryName());
        vo.setSortOrder(category.getSortOrder());
        vo.setStatus(category.getStatus().getCode());
        vo.setCreator(category.getCreator());
        vo.setCreatedTime(category.getCreatedTime());
        vo.setUpdatedTime(category.getUpdatedTime());

        return vo;
    }

    /**
     * 转换配置项实体为VO
     */
    public static ConfigItemVO convertToItemVO(ConfigItemEntity item) {
        ConfigItemVO vo = new ConfigItemVO();
        vo.setId(item.getId().getId());
        vo.setCategoryId(item.getCategoryId().getId());
        vo.setItemCode(item.getItemCode());
        vo.setItemName(item.getItemName());
        vo.setItemValue(item.getItemValue());
        vo.setStatus(item.getStatus().name());
        vo.setCreator(item.getCreator());
        vo.setCreatedTime(item.getCreatedTime());
        vo.setUpdatedTime(item.getUpdatedTime());

        return vo;
    }

    /**
     * 转换为节点树VO
     */
    public static TemplateNodeTreeVO convertToNodeTreeVO(StructureTemplateNodeEntity node) {
        return TemplateNodeTreeVO.builder()
                .id(node.getId() == null ? null : node.getId().getId())
                .nodeCode(node.getNodeCode())
                .nodeName(node.getNodeName())
                .nodeNameEn(node.getNodeNameEn())
                .nodeType(node.getNodeType().name())
                .originId(node.getOriginId())
                .status(node.getStatus().getCode())
                .sortOrder(node.getSortOrder())
                .parentId(node.getParentId() != null ? node.getParentId().getId() : null)
                .children(new ArrayList<>())
                .build();
    }

    /**
     * 转换为模板基本VO
     */
    public static TemplateBaseVO convertToTemplateBaseVO(StructureTemplateEntity template) {
        return TemplateBaseVO.builder()
                .id(template.getId() != null ? template.getId().getId() : null)
                .templateCode(template.getTemplateCode().getCode())
                .templateName(template.getTemplateName())
                .version(template.getVersion())
                .sourceTemplateId(template.getSourceTemplateId() != null ? template.getSourceTemplateId().getId() : null)
                .status(template.getStatus().name())
                .creator(template.getCreator())
                .createdTime(template.getCreatedTime())
                .updatedTime(template.getUpdatedTime())
                .build();
    }

    /**
     * 转换为节点VO
     */
    public static TemplateNodeVO convertToNodeVO(StructureTemplateNodeEntity node) {
        return TemplateNodeVO.builder()
                .id(node.getId() == null ? null : node.getId().getId())
                .templateId(node.getTemplateId().getId())
                .parentId(node.getParentId() != null ? node.getParentId().getId() : null)
                .nodeCode(node.getNodeCode())
                .nodeName(node.getNodeName())
                .nodeNameEn(node.getNodeNameEn())
                .nodeType(node.getNodeType().name())
                .sortOrder(node.getSortOrder())
                .status(node.getStatus().name())
                .creator(node.getCreator())
                .createdTime(node.getCreatedTime())
                .updatedTime(node.getUpdatedTime())
                .build();
    }

}
