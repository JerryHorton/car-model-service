package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IConfigService;
import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.ConfigCategoryVO;
import cn.cug.sxy.api.vo.ConfigItemVO;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.merge.ConfigCategoryDraftMerge;
import cn.cug.sxy.domain.draft.service.merge.ConfigItemDraftMerge;
import cn.cug.sxy.domain.usage.model.entity.ConfigCategoryEntity;
import cn.cug.sxy.domain.usage.model.entity.ConfigItemEntity;
import cn.cug.sxy.domain.usage.model.valobj.ConfigCategoryId;
import cn.cug.sxy.domain.usage.model.valobj.ConfigItemId;
import cn.cug.sxy.domain.usage.service.ConfigQueryService;
import cn.cug.sxy.domain.usage.service.IConfigManagementService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/8/6 19:32
 * @Description
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/config/")
public class ConfigController implements IConfigService {

    private final IConfigManagementService configManagementService;
    private final ConfigQueryService configQueryService;
    private final ConfigCategoryDraftMerge configCategoryDraftMerge;
    private final ConfigItemDraftMerge configItemDraftMerge;

    public ConfigController(IConfigManagementService configManagementService, 
                           ConfigQueryService configQueryService,
                           ConfigCategoryDraftMerge configCategoryDraftMerge,
                           ConfigItemDraftMerge configItemDraftMerge) {
        this.configManagementService = configManagementService;
        this.configQueryService = configQueryService;
        this.configCategoryDraftMerge = configCategoryDraftMerge;
        this.configItemDraftMerge = configItemDraftMerge;
    }

    @RequestMapping(value = "create_category", method = RequestMethod.POST)
    @Override
    public Response<ConfigCategoryVO> createCategory(@RequestBody @Valid ConfigCategoryCreateRequestDTO requestDTO) {
        String categoryName = requestDTO.getCategoryName();
        String categoryCode = requestDTO.getCategoryCode();
        String creator = requestDTO.getCreator();
        log.info("创建配置类别 categoryName={}, categoryCode={}, creator={}", categoryName, categoryCode, creator);

        return ControllerHelper.execute(() -> {
            ConfigCategoryEntity category = configManagementService.createCategoryDraft(
                    categoryCode, 
                    categoryName, 
                    requestDTO.getSortOrder(), 
                    creator, 
                    CurrentUserContext.sessionId(), 
                    CurrentUserContext.scopeId());
            ConfigCategoryVO categoryVO = ToVOConverter.convertToCategoryVO(category);
            log.info("创建配置类别草稿成功 categoryName={}, categoryCode={}, creator={}",
                    categoryName, categoryCode, creator);
            return categoryVO;
        }, "创建配置类别 categoryCode=" + categoryCode);
    }

    @RequestMapping(value = "update_category", method = RequestMethod.POST)
    @Override
    public Response<ConfigCategoryVO> updateCategory(@RequestBody @Valid ConfigCategoryUpdateRequestDTO requestDTO) {
        Long categoryId = requestDTO.getCategoryId();
        String categoryCode = requestDTO.getCategoryCode();
        String categoryName = requestDTO.getCategoryName();
        Integer sortOrder = requestDTO.getSortOrder();
        log.info("更新配置类别 categoryId={}, categoryCode={}, categoryName={}, sortOrder={}",
                categoryId, categoryCode, categoryName, sortOrder);

        return ControllerHelper.execute(() -> {
            ConfigCategoryEntity category = configManagementService.updateCategoryWithDraft(
                    new ConfigCategoryId(categoryId),
                    categoryCode,
                    categoryName,
                    sortOrder,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            ConfigCategoryVO categoryVO = ToVOConverter.convertToCategoryVO(category);
            log.info("更新配置类别草稿成功 categoryId={}, categoryName={}, categoryCode={}, sortOrder={}",
                    categoryId, categoryName, categoryCode, sortOrder);
            return categoryVO;
        }, "更新配置类别 categoryId=" + categoryId);
    }

    @RequestMapping(value = "get_categories", method = RequestMethod.GET)
    @Override
    public Response<List<ConfigCategoryVO>> getCategories() {
        log.info("查询所有可用配置类别");

        return ControllerHelper.execute(() -> {
            List<ConfigCategoryEntity> categories = configQueryService.findAllEnabledCategories();
            // 合并草稿
            List<ConfigCategoryEntity> mergedCategories = configCategoryDraftMerge.mergeList(categories);
            List<ConfigCategoryVO> categoryVOS = mergedCategories.stream()
                    .map(ToVOConverter::convertToCategoryVO)
                    .collect(Collectors.toList());
            log.info("查询所有可用配置类别成功");
            return categoryVOS;
        }, "查询所有可用配置类别");
    }

    @RequestMapping(value = "search_categories", method = RequestMethod.POST)
    @Override
    public Response<List<ConfigCategoryVO>> searchCategories(@RequestBody SearchConfigCategoryRequestDTO requestDTO) {
        String categoryCode = requestDTO.getCategoryCode();
        String nameKeyword = requestDTO.getNameKeyword();
        log.info("查询配置类别 categoryCode={}, nameKeyword={}", categoryCode, nameKeyword);

        return ControllerHelper.execute(() -> {
            List<ConfigCategoryEntity> categories = configQueryService.searchCategories(categoryCode, nameKeyword);
            // 合并草稿
            List<ConfigCategoryEntity> mergedCategories = configCategoryDraftMerge.mergeList(categories);
            List<ConfigCategoryVO> categoryVOS = mergedCategories.stream()
                    .map(ToVOConverter::convertToCategoryVO)
                    .collect(Collectors.toList());
            log.info("查询配置类别成功 categoryCode={}, nameKeyword={}, resultSize={}", categoryCode, nameKeyword, categoryVOS.size());
            return categoryVOS;
        }, "查询配置类别 categoryCode=" + categoryCode);
    }

    @RequestMapping(value = "delete_category", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteCategory(@RequestParam Long categoryId) {
        log.info("删除配置类别 categoryId={}", categoryId);

        return ControllerHelper.executeWithFailureData(() -> {
            if (categoryId == null) {
                throw new IllegalArgumentException("配置类别ID不能为空");
            }
            boolean deleted = configManagementService.deleteCategoryWithDraft(
                    new ConfigCategoryId(categoryId), 
                    CurrentUserContext.sessionId(), 
                    CurrentUserContext.scopeId());
            log.info("删除配置类别草稿成功 categoryId={}, deleted={}", categoryId, deleted);
            return deleted;
        }, "删除配置类别 categoryId=" + categoryId, false);
    }

    @RequestMapping(value = "create_config_item", method = RequestMethod.POST)
    @Override
    public Response<ConfigItemVO> createConfigItem(@RequestBody @Valid ConfigItemCreateRequestDTO requestDTO) {
        Long categoryId = requestDTO.getCategoryId();
        String itemCode = requestDTO.getItemCode();
        String itemName = requestDTO.getItemName();
        String itemValue = requestDTO.getItemValue();
        String creator = requestDTO.getCreator();

        return ControllerHelper.execute(() -> {
            ConfigItemEntity configItemEntity = configManagementService.createConfigItemDraft(
                    new ConfigCategoryId(categoryId),
                    itemCode,
                    itemName,
                    itemValue,
                    creator,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            ConfigItemVO configItemVO = ToVOConverter.convertToItemVO(configItemEntity);
            log.info("创建配置项草稿成功 categoryId={}, itemCode={}, itemName={}, itemValue={}, creator={}",
                    categoryId, itemCode, itemName, itemValue, creator);
            return configItemVO;
        }, "创建配置项 itemCode=" + itemCode);
    }

    @RequestMapping(value = "update_config_item", method = RequestMethod.POST)
    @Override
    public Response<ConfigItemVO> updateConfigItem(@RequestBody @Valid ConfigItemUpdateRequestDTO requestDTO) {
        Long itemId = requestDTO.getItemId();
        Long categoryId = requestDTO.getCategoryId();
        String itemCode = requestDTO.getItemCode();
        String itemName = requestDTO.getItemName();
        String itemValue = requestDTO.getItemValue();
        log.info("更新配置项 itemId={}, categoryId={}, itemCode={}, itemName={}, itemValue={}",
                itemId, categoryId, itemCode, itemName, itemValue);

        return ControllerHelper.execute(() -> {
            ConfigItemEntity configItemEntity = configManagementService.updateConfigItemWithDraft(
                    new ConfigItemId(itemId),
                    itemCode,
                    itemName,
                    itemValue,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            ConfigItemVO configItemVO = ToVOConverter.convertToItemVO(configItemEntity);
            log.info("更新配置项草稿成功 itemId={}, categoryId={}, itemCode={}, itemName={}, itemValue={}",
                    itemId, categoryId, itemCode, itemName, itemValue);
            return configItemVO;
        }, "更新配置项 itemId=" + itemId);
    }


    @RequestMapping(value = "get_config_items", method = RequestMethod.GET)
    @Override
    public Response<List<ConfigItemVO>> getConfigItems(@RequestParam("categoryId") Long categoryId) {
        log.info("查询配置项 categoryId={}", categoryId);

        return ControllerHelper.execute(() -> {
            if (categoryId == null) {
                throw new IllegalArgumentException("配置类别ID不能为空");
            }
            List<ConfigItemEntity> items = configQueryService.findEnabledItemsByCategoryId(new ConfigCategoryId(categoryId));
            // 合并草稿
            List<ConfigItemEntity> mergedItems = configItemDraftMerge.mergeList(items);
            List<ConfigItemVO> itemVOS = mergedItems.stream()
                    .map(ToVOConverter::convertToItemVO)
                    .collect(Collectors.toList());
            log.info("查询配置项成功 categoryId={}, resultSize={}", categoryId, itemVOS.size());
            return itemVOS;
        }, "查询配置项 categoryId=" + categoryId);
    }

    @RequestMapping(value = "search_config_items", method = RequestMethod.GET)
    @Override
    public Response<List<ConfigItemVO>> searchConfigItems(@RequestParam("keyword") String keyword) {
        log.info("搜索配置项 keyword={}", keyword);

        return ControllerHelper.execute(() -> {
            if (StringUtils.isBlank(keyword)) {
                throw new IllegalArgumentException("搜索关键词不能为空");
            }
            List<ConfigItemEntity> items = configQueryService.searchItemsByKeyword(keyword);
            // 合并草稿
            List<ConfigItemEntity> mergedItems = configItemDraftMerge.mergeList(items);
            List<ConfigItemVO> itemVOS = mergedItems.stream()
                    .map(ToVOConverter::convertToItemVO)
                    .collect(Collectors.toList());
            log.info("搜索配置项成功 keyword={}, resultSize={}", keyword, itemVOS.size());
            return itemVOS;
        }, "搜索配置项 keyword=" + keyword);
    }

    @RequestMapping(value = "delete_config_item", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteConfigItem(@RequestParam Long itemId) {
        log.info("删除配置项 itemId={}", itemId);

        return ControllerHelper.executeWithFailureData(() -> {
            if (itemId == null) {
                throw new IllegalArgumentException("配置项ID不能为空");
            }
            boolean result = configManagementService.deleteConfigItemWithDraft(
                    new ConfigItemId(itemId), 
                    CurrentUserContext.sessionId(), 
                    CurrentUserContext.scopeId());
            log.info("删除配置项草稿成功 itemId={}, result={}", itemId, result);
            return result;
        }, "删除配置项 itemId=" + itemId, false);
    }

}
