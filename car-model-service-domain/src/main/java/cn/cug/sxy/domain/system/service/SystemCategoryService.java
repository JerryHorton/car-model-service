package cn.cug.sxy.domain.system.service;

import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.system.adapter.repository.ISystemCategoryRepository;
import cn.cug.sxy.domain.system.adapter.repository.ISystemGroupRepository;
import cn.cug.sxy.domain.system.model.entity.SystemCategoryEntity;
import cn.cug.sxy.domain.system.model.valobj.CategoryCode;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/28 09:15
 * @Description 系统大类服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class SystemCategoryService implements ISystemCategoryService {

    private final ISystemCategoryRepository systemCategoryRepository;
    private final ISystemGroupRepository systemGroupRepository;
    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    public SystemCategoryService(
            ISystemCategoryRepository systemCategoryRepository,
            ISystemGroupRepository systemGroupRepository,
            IEditDraftService editDraftService,
            ObjectMapper objectMapper) {
        this.systemCategoryRepository = systemCategoryRepository;
        this.systemGroupRepository = systemGroupRepository;
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    @Override
    public SystemCategoryEntity createCategory(CategoryCode categoryCode, String categoryName, String categoryNameEn, Integer sortOrder, String creator) {
        // 检查编码是否已存在
        if (systemCategoryRepository.existsByCategoryCode(categoryCode)) {
            throw new IllegalArgumentException("系统大类编码[" + categoryCode.getCode() + "]已存在");
        }
        // 创建系统大类实体
        SystemCategoryEntity entity = SystemCategoryEntity.create(categoryCode, categoryName, categoryNameEn, sortOrder, creator);
        // 保存实体
        systemCategoryRepository.save(entity);

        return entity;
    }

    @Override
    public boolean updateCategory(CategoryId categoryId, CategoryCode categoryCode, String categoryName, String categoryNameEn, Integer sortOrder, Status status) {
        // 检查大类是否存在
        Optional<SystemCategoryEntity> systemCategoryEntityOpt = systemCategoryRepository.findById(categoryId);
        if (systemCategoryEntityOpt.isEmpty()) {
            return false;
        }
        // 检查编码是否已存在
        SystemCategoryEntity systemCategoryEntity = systemCategoryEntityOpt.get();
        if (!systemCategoryEntity.getCategoryCode().equals(categoryCode) && systemCategoryRepository.existsByCategoryCode(categoryCode)) {
            throw new AppException("系统大类编码[" + categoryCode.getCode() + "]已存在");
        }
        systemCategoryEntity.update(categoryCode, categoryName, categoryNameEn, sortOrder, status);

        return systemCategoryRepository.update(systemCategoryEntity) > 0;
    }

    @Override
    public boolean updateStatus(CategoryId categoryId, Status status) {
        Optional<SystemCategoryEntity> systemCategoryEntityOpt = systemCategoryRepository.findById(categoryId);
        if (systemCategoryEntityOpt.isEmpty()) {
            return false;
        }
        SystemCategoryEntity systemCategoryEntity = systemCategoryEntityOpt.get();
        systemCategoryEntity.updateStatus(status);
        return systemCategoryRepository.update(systemCategoryEntity) > 0;
    }

    @Override
    public SystemCategoryEntity findById(CategoryId categoryId) {
        Optional<SystemCategoryEntity> systemCategoryEntityOpt = systemCategoryRepository.findById(categoryId);
        return systemCategoryEntityOpt.orElse(null);
    }

    @Override
    public SystemCategoryEntity findByCode(CategoryCode categoryCode) {
        Optional<SystemCategoryEntity> systemCategoryEntityOpt = systemCategoryRepository.findByCategoryCode(categoryCode);
        return systemCategoryEntityOpt.orElse(null);
    }

    @Override
    public List<SystemCategoryEntity> findAll() {
        return systemCategoryRepository.findAll();
    }

    @Override
    public List<SystemCategoryEntity> findByStatus(Status status) {
        return systemCategoryRepository.findByStatus(status.getCode());
    }

    @Override
    public List<SystemCategoryEntity> findByNameLike(String categoryName) {
        return systemCategoryRepository.findByCategoryNameLike(categoryName);
    }

    @Override
    public boolean isCodeExists(CategoryCode categoryCode) {
        return systemCategoryRepository.existsByCategoryCode(categoryCode);
    }

    @Override
    @Transactional
    public boolean deleteCategory(CategoryId categoryId) {
        if (categoryId == null) {
            return false;
        }
        // 先删除该大类下的所有分组
        systemGroupRepository.deleteByCategoryId(categoryId);
        // 再删除大类
        return systemCategoryRepository.deleteById(categoryId) > 0;
    }

    @Override
    @Transactional
    public boolean logicalDeleteCategory(CategoryId categoryId) {
        if (categoryId == null) {
            return false;
        }
        // 先逻辑删除该大类下的所有分组
        systemGroupRepository.logicalDeleteByCategoryId(categoryId);
        // 再逻辑删除大类
        return systemCategoryRepository.logicalDeleteById(categoryId) > 0;
    }

    @Override
    public SystemCategoryEntity createCategoryDraft(CategoryCode categoryCode, String categoryName, String categoryNameEn, Integer sortOrder, String creator, Long sessionId, String scopeId) {
        // 检查编码唯一性
        if (systemCategoryRepository.existsByCategoryCode(categoryCode)) {
            throw new AppException("系统大类编码已存在: " + categoryCode.getCode());
        }
        // 创建实体
        SystemCategoryEntity category = SystemCategoryEntity.create(categoryCode, categoryName, categoryNameEn, sortOrder, creator);
        // 保存草稿
        try {
            String newContent = objectMapper.writeValueAsString(category);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.SYSTEM_CATEGORY.name(),
                    CurrentUserContext.username(),
                    EditType.CREATE.name(),
                    null,  // 新建时targetId为null
                    null,  // 新建时没有原始内容
                    newContent,
                    Status.ENABLED.name(),
                    "创建系统大类"
            );
            log.info("创建系统大类草稿成功 categoryCode={}", categoryCode.getCode());
        } catch (JsonProcessingException e) {
            log.error("创建系统大类草稿失败 categoryCode={}", categoryCode.getCode(), e);
            throw new AppException("创建系统大类草稿失败");
        }

        return category;
    }

    @Override
    public SystemCategoryEntity updateCategoryWithDraft(CategoryId categoryId, CategoryCode categoryCode, String categoryName, String categoryNameEn, Integer sortOrder, Status status, Long sessionId, String scopeId) {
        // 获取原始实体
        Optional<SystemCategoryEntity> categoryOpt = systemCategoryRepository.findById(categoryId);
        if (categoryOpt.isEmpty()) {
            throw new AppException("系统大类不存在，ID: " + categoryId.getId());
        }
        SystemCategoryEntity originalCategory = categoryOpt.get();
        // 检查编码唯一性
        if (!originalCategory.getCategoryCode().equals(categoryCode) && systemCategoryRepository.existsByCategoryCode(categoryCode)) {
            throw new AppException("系统大类编码已存在: " + categoryCode.getCode());
        }
        // 保存草稿
        SystemCategoryEntity updated;
        try {
            String originContent = objectMapper.writeValueAsString(originalCategory);
            // 更新后的实体
            updated = originalCategory.update(categoryCode, categoryName, categoryNameEn, sortOrder, status);
            String newContent = objectMapper.writeValueAsString(updated);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.SYSTEM_CATEGORY.name(),
                    CurrentUserContext.username(),
                    EditType.UPDATE.name(),
                    categoryId.getId(),
                    originContent,
                    newContent,
                    Status.ENABLED.name(),
                    "更新系统大类"
            );
            log.info("更新系统大类草稿成功 categoryId={}", categoryId.getId());
        } catch (JsonProcessingException e) {
            log.error("更新系统大类草稿失败 categoryId={}", categoryId.getId(), e);
            throw new AppException("更新系统大类草稿失败");
        }

        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCategoryWithDraft(CategoryId categoryId, Long sessionId, String scopeId) {
        if (categoryId == null) {
            throw new IllegalArgumentException("系统大类ID不能为空");
        }
        // 获取实体
        Optional<SystemCategoryEntity> categoryOpt = systemCategoryRepository.findById(categoryId);
        if (categoryOpt.isEmpty()) {
            throw new AppException("系统大类不存在，ID: " + categoryId.getId());
        }
        SystemCategoryEntity category = categoryOpt.get();
        // 保存删除草稿
        try {
            String originContent = objectMapper.writeValueAsString(category);
            category.delete();
            String newContent = objectMapper.writeValueAsString(category);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.SYSTEM_CATEGORY.name(),
                    CurrentUserContext.username(),
                    EditType.DELETE.name(),
                    categoryId.getId(),
                    originContent,
                    newContent,
                    Status.ENABLED.name(),
                    "删除系统大类"
            );
            log.info("删除系统大类草稿成功 categoryId={}", categoryId.getId());

            return true;
        } catch (JsonProcessingException e) {
            log.error("删除系统大类草稿失败 categoryId={}", categoryId.getId(), e);
            throw new AppException("删除系统大类草稿失败");
        }
    }

    @Override
    public boolean occupyAtomic(CategoryId categoryId, String editor) {
        return systemCategoryRepository.occupyAtomic(categoryId, editor);
    }

    @Override
    public int clearEditor(Long categoryId, String editor) {
        return systemCategoryRepository.clearEditor(categoryId, editor);
    }

}
