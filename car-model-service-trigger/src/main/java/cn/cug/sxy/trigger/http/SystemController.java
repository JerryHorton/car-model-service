package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.ISystemService;
import cn.cug.sxy.api.dto.SystemCategoryCreateRequestDTO;
import cn.cug.sxy.api.dto.SystemCategoryUpdateRequestDTO;
import cn.cug.sxy.api.dto.SystemGroupCreateRequestDTO;
import cn.cug.sxy.api.dto.SystemGroupUpdateRequestDTO;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.SystemCategoryVO;
import cn.cug.sxy.api.vo.SystemGroupVO;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.merge.SystemCategoryDraftMerge;
import cn.cug.sxy.domain.draft.service.merge.SystemGroupDraftMerge;
import cn.cug.sxy.domain.system.model.entity.SystemCategoryEntity;
import cn.cug.sxy.domain.system.model.entity.SystemGroupEntity;
import cn.cug.sxy.domain.system.model.valobj.CategoryCode;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.domain.system.model.valobj.GroupCode;
import cn.cug.sxy.domain.system.model.valobj.GroupId;
import cn.cug.sxy.domain.system.service.ISystemCategoryService;
import cn.cug.sxy.domain.system.service.ISystemGroupService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.types.enums.Status;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/9/10 10:16
 * @Description 汽车系统领域控制器
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/system/")
public class SystemController implements ISystemService {

    private final ISystemCategoryService systemCategoryService;
    private final ISystemGroupService systemGroupService;
    private final SystemCategoryDraftMerge systemCategoryDraftMerge;
    private final SystemGroupDraftMerge systemGroupDraftMerge;
    private final ToVOConverter toVOConverter;

    public SystemController(
            ISystemCategoryService systemCategoryService,
            ISystemGroupService systemGroupService,
            SystemCategoryDraftMerge systemCategoryDraftMerge,
            SystemGroupDraftMerge systemGroupDraftMerge,
            ToVOConverter toVOConverter) {
        this.systemCategoryService = systemCategoryService;
        this.systemGroupService = systemGroupService;
        this.systemCategoryDraftMerge = systemCategoryDraftMerge;
        this.systemGroupDraftMerge = systemGroupDraftMerge;
        this.toVOConverter = toVOConverter;
    }

    @RequestMapping(value = "create_category", method = RequestMethod.POST)
    @Override
    public Response<SystemCategoryVO> createCategory(@RequestBody @Valid SystemCategoryCreateRequestDTO requestDTO) {
        String categoryCode = requestDTO.getCategoryCode();
        String categoryName = requestDTO.getCategoryName();
        String categoryNameEn = requestDTO.getCategoryNameEn();
        Integer sortOrder = requestDTO.getSortOrder();
        String creator = requestDTO.getCreator();
        log.info("创建系统大类 categoryCode={}, categoryName={}, categoryNameEn={}, sortOrder={}, creator={}",
                categoryCode, categoryName, categoryNameEn, sortOrder, creator);

        return ControllerHelper.execute(() -> {
            SystemCategoryEntity entity = systemCategoryService.createCategoryDraft(
                    new CategoryCode(categoryCode),
                    categoryName,
                    categoryNameEn,
                    sortOrder,
                    creator,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            SystemCategoryVO vo = toVOConverter.convertToCategoryVO(entity);
            log.info("创建系统大类草稿成功 categoryCode={}, categoryName={}",
                    categoryCode, categoryName);
            return vo;
        }, "创建系统大类 categoryCode=" + categoryCode);
    }

    @RequestMapping(value = "update_category", method = RequestMethod.POST)
    @Override
    public Response<SystemCategoryVO> updateCategory(@RequestBody @Valid SystemCategoryUpdateRequestDTO requestDTO) {
        Long categoryId = requestDTO.getCategoryId();
        String categoryCode = requestDTO.getCategoryCode();
        String categoryName = requestDTO.getCategoryName();
        String categoryNameEn = requestDTO.getCategoryNameEn();
        Integer sortOrder = requestDTO.getSortOrder();
        log.info("更新系统大类 categoryId={}, categoryCode={}, categoryName={}, categoryNameEn={}, sortOrder={}",
                categoryId, categoryCode, categoryName, categoryNameEn, sortOrder);

        return ControllerHelper.execute(() -> {
            SystemCategoryEntity entity = systemCategoryService.updateCategoryWithDraft(
                    new CategoryId(categoryId),
                    new CategoryCode(categoryCode),
                    categoryName,
                    categoryNameEn,
                    sortOrder,
                    Status.fromCode(requestDTO.getStatus()),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            SystemCategoryVO vo = toVOConverter.convertToCategoryVO(entity);
            log.info("更新系统大类草稿成功 categoryId={}, categoryCode={}, categoryName={}",
                    categoryId, categoryCode, categoryName);
            return vo;
        }, "更新系统大类 categoryId=" + categoryId);
    }

    @RequestMapping(value = "get_all_categories", method = RequestMethod.GET)
    @Override
    public Response<List<SystemCategoryVO>> getAllCategories() {
        log.info("获取所有系统大类");

        return ControllerHelper.execute(() -> {
            List<SystemCategoryEntity> entities = systemCategoryService.findAll();
            // 合并草稿
            List<SystemCategoryEntity> mergedEntities = systemCategoryDraftMerge.mergeList(entities);
            List<SystemCategoryVO> vos = mergedEntities.stream()
                    .map(toVOConverter::convertToCategoryVO)
                    .collect(Collectors.toList());
            log.info("获取所有系统大类成功，数量={}", vos.size());
            return vos;
        }, "获取所有系统大类");
    }

    @RequestMapping(value = "create_group", method = RequestMethod.POST)
    @Override
    public Response<SystemGroupVO> createGroup(@RequestBody @Valid SystemGroupCreateRequestDTO requestDTO) {
        Long categoryId = requestDTO.getCategoryId();
        String groupCode = requestDTO.getGroupCode();
        String groupName = requestDTO.getGroupName();
        String groupNameEn = requestDTO.getGroupNameEn();
        Integer sortOrder = requestDTO.getSortOrder();
        String creator = requestDTO.getCreator();
        log.info("创建系统分组 categoryId={}, groupCode={}, groupName={}, groupNameEn={}, sortOrder={}, creator={}",
                categoryId, groupCode, groupName, groupNameEn, sortOrder, creator);

        return ControllerHelper.execute(() -> {
            SystemGroupEntity entity = systemGroupService.createGroupDraft(
                    new CategoryId(categoryId),
                    new GroupCode(groupCode),
                    groupName,
                    groupNameEn,
                    sortOrder,
                    creator,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );

            SystemGroupVO vo = toVOConverter.convertToGroupVO(entity);
            log.info("创建系统分组草稿成功 categoryId={}, groupCode={}, groupName={}",
                    categoryId, groupCode, groupName);
            return vo;
        }, "创建系统分组 groupCode=" + groupCode);
    }

    @RequestMapping(value = "update_group", method = RequestMethod.POST)
    @Override
    public Response<SystemGroupVO> updateGroup(@RequestBody @Valid SystemGroupUpdateRequestDTO requestDTO) {
        Long groupId = requestDTO.getGroupId();
        Long categoryId = requestDTO.getCategoryId();
        String groupCode = requestDTO.getGroupCode();
        String groupName = requestDTO.getGroupName();
        String groupNameEn = requestDTO.getGroupNameEn();
        Integer sortOrder = requestDTO.getSortOrder();
        log.info("更新系统分组 groupId={}, categoryId={}, groupCode={}, groupName={}, groupNameEn={}, sortOrder={}",
                groupId, categoryId, groupCode, groupName, groupNameEn, sortOrder);

        return ControllerHelper.execute(() -> {
            SystemGroupEntity entity = systemGroupService.updateGroupWithDraft(
                    new GroupId(groupId),
                    new CategoryId(categoryId),
                    new GroupCode(groupCode),
                    groupName,
                    groupNameEn,
                    sortOrder,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            SystemGroupVO vo = toVOConverter.convertToGroupVO(entity);
            log.info("更新系统分组草稿成功 groupId={}, groupCode={}, groupName={}",
                    groupId, groupCode, groupName);
            return vo;
        }, "更新系统分组 groupId=" + groupId);
    }

    @RequestMapping(value = "get_groups_by_category", method = RequestMethod.GET)
    @Override
    public Response<List<SystemGroupVO>> getGroupsByCategoryId(@RequestParam Long categoryId) {
        log.info("根据大类ID获取系统分组 categoryId={}", categoryId);

        return ControllerHelper.execute(() -> {
            List<SystemGroupEntity> entities = systemGroupService.findByCategoryId(new CategoryId(categoryId));
            // 合并草稿
            List<SystemGroupEntity> mergedEntities = systemGroupDraftMerge.mergeList(entities);
            List<SystemGroupVO> vos = mergedEntities.stream()
                    .map(toVOConverter::convertToGroupVO)
                    .collect(Collectors.toList());
            log.info("根据大类ID获取系统分组成功 categoryId={}, 数量={}", categoryId, vos.size());
            return vos;
        }, "根据大类ID获取系统分组 categoryId=" + categoryId);
    }

    @RequestMapping(value = "delete_category", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteCategory(@RequestParam Long categoryId) {
        log.info("删除系统大类 categoryId={}", categoryId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = systemCategoryService.deleteCategoryWithDraft(
                    new CategoryId(categoryId),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            log.info("删除系统大类草稿成功 categoryId={}, result={}", categoryId, result);
            return result;
        }, "删除系统大类 categoryId=" + categoryId, false);
    }

    @RequestMapping(value = "delete_group", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteGroup(@RequestParam Long groupId) {
        log.info("删除系统分组 groupId={}", groupId);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean result = systemGroupService.deleteGroupWithDraft(
                    new GroupId(groupId),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            log.info("删除系统分组草稿成功 groupId={}, result={}", groupId, result);
            return result;
        }, "删除系统分组 groupId=" + groupId, false);
    }

}
