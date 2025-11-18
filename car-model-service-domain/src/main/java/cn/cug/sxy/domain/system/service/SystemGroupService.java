package cn.cug.sxy.domain.system.service;

import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.system.adapter.repository.ISystemGroupRepository;
import cn.cug.sxy.domain.system.model.entity.SystemGroupEntity;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.domain.system.model.valobj.GroupCode;
import cn.cug.sxy.domain.system.model.valobj.GroupId;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/28 13:44
 * @Description 系统分组服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class SystemGroupService implements ISystemGroupService {

    private final ISystemGroupRepository systemGroupRepository;
    private final IEditDraftService editDraftService;
    private final ObjectMapper objectMapper;

    public SystemGroupService(
            ISystemGroupRepository systemGroupRepository,
            IEditDraftService editDraftService,
            ObjectMapper objectMapper) {
        this.systemGroupRepository = systemGroupRepository;
        this.editDraftService = editDraftService;
        this.objectMapper = objectMapper;
    }

    @Override
    public SystemGroupEntity createGroup(CategoryId categoryId, GroupCode groupCode, String groupName, String groupNameEn, Integer sortOrder, String creator) {
        // 检查编码是否已存在
        if (systemGroupRepository.existsByGroupCode(groupCode)) {
            throw new IllegalArgumentException("系统分组编码[" + groupCode.getCode() + "]已存在");
        }
        // 创建系统分组实体
        SystemGroupEntity entity = SystemGroupEntity.create(categoryId, groupCode, groupName, groupNameEn, sortOrder, creator);
        // 保存实体
        systemGroupRepository.save(entity);

        return entity;
    }

    @Override
    public boolean updateGroup(GroupId groupId, CategoryId categoryId, GroupCode groupCode, String groupName, String groupNameEn, Integer sortOrder) {
        // 查找系统分组
        Optional<SystemGroupEntity> optionalEntity = systemGroupRepository.findByGroupCode(groupCode);
        if (optionalEntity.isEmpty()) {
            return false;
        }
        // 更新系统分组
        SystemGroupEntity entity = optionalEntity.get();
        entity.update(categoryId, groupCode, groupName, groupNameEn, sortOrder);

        // 保存更新
        return systemGroupRepository.update(entity) > 0;
    }

    @Override
    public boolean updateStatus(GroupCode groupCode, Status status) {
        // 查找系统分组
        Optional<SystemGroupEntity> optionalEntity = systemGroupRepository.findByGroupCode(groupCode);
        if (optionalEntity.isEmpty()) {
            return false;
        }
        // 更新状态
        SystemGroupEntity entity = optionalEntity.get();
        entity.updateStatus(status);

        // 保存更新
        return systemGroupRepository.update(entity) > 0;
    }

    @Override
    public SystemGroupEntity findByCode(GroupCode groupCode) {
        if (groupCode == null) {
            return null;
        }
        Optional<SystemGroupEntity> optionalEntityOpt = systemGroupRepository.findByGroupCode(groupCode);
        return optionalEntityOpt.orElse(null);
    }

    @Override
    public List<SystemGroupEntity> findByCategoryId(CategoryId categoryId) {
        if (categoryId == null) {
            return Collections.emptyList();
        }

        return systemGroupRepository.findByCategoryId(categoryId);
    }

    @Override
    public List<SystemGroupEntity> findAll() {
        return systemGroupRepository.findAll();
    }

    @Override
    public List<SystemGroupEntity> findByStatus(Status status) {
        if (status == null) {
            return Collections.emptyList();
        }

        return systemGroupRepository.findByStatus(status.getCode());
    }

    @Override
    public List<SystemGroupEntity> findByNameLike(String groupName) {
        if (groupName == null || groupName.isEmpty()) {
            return Collections.emptyList();
        }

        return systemGroupRepository.findByGroupNameLike(groupName);
    }

    @Override
    public boolean isCodeExists(GroupCode groupCode) {
        return systemGroupRepository.existsByGroupCode(groupCode);
    }

    @Override
    public boolean deleteGroup(GroupId groupId) {
        if (groupId == null) {
            return false;
        }

        return systemGroupRepository.deleteById(groupId) > 0;
    }

    @Override
    public boolean logicalDeleteGroup(GroupId groupId) {
        if (groupId == null) {
            return false;
        }

        return systemGroupRepository.logicalDeleteById(groupId) > 0;
    }

    @Override
    public boolean deleteGroupsByCategoryId(CategoryId categoryId) {
        if (categoryId == null) {
            return false;
        }

        return systemGroupRepository.deleteByCategoryId(categoryId) > 0;
    }

    @Override
    public boolean logicalDeleteGroupsByCategoryId(CategoryId categoryId) {
        if (categoryId == null) {
            return false;
        }

        return systemGroupRepository.logicalDeleteByCategoryId(categoryId) > 0;
    }

    @Override
    public SystemGroupEntity createGroupDraft(CategoryId categoryId, GroupCode groupCode, String groupName, String groupNameEn, Integer sortOrder, String creator, Long sessionId, String scopeId) {
        // 检查编码唯一性
        if (systemGroupRepository.existsByGroupCode(groupCode)) {
            throw new AppException("系统分组编码已存在: " + groupCode.getCode());
        }
        // 创建实体
        SystemGroupEntity group = SystemGroupEntity.create(categoryId, groupCode, groupName, groupNameEn, sortOrder, creator);
        // 保存草稿
        try {
            String newContent = objectMapper.writeValueAsString(group);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.SYSTEM_GROUP.name(),
                    CurrentUserContext.username(),
                    EditType.CREATE.name(),
                    null,  // 新建时targetId为null
                    null,  // 新建时没有原始内容
                    newContent,
                    Status.ENABLED.name(),
                    "创建系统分组"
            );
            log.info("创建系统分组草稿成功 groupCode={}", groupCode.getCode());
        } catch (JsonProcessingException e) {
            log.error("创建系统分组草稿失败 groupCode={}", groupCode.getCode(), e);
            throw new AppException("创建系统分组草稿失败");
        }

        return group;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemGroupEntity updateGroupWithDraft(GroupId groupId, CategoryId categoryId, GroupCode groupCode, String groupName, String groupNameEn, Integer sortOrder, Long sessionId, String scopeId) {
        // 获取原始实体
        Optional<SystemGroupEntity> groupOpt = systemGroupRepository.findByGroupCode(groupCode);
        if (groupOpt.isEmpty()) {
            throw new AppException("系统分组不存在，编码: " + groupCode.getCode());
        }
        SystemGroupEntity originalGroup = groupOpt.get();
        // 创建更新后的实体
        SystemGroupEntity updatedGroup = SystemGroupEntity.builder()
                .groupId(groupId)
                .categoryId(categoryId)
                .groupCode(groupCode)
                .groupName(groupName)
                .groupNameEn(groupNameEn)
                .sortOrder(sortOrder)
                .status(originalGroup.getStatus())
                .creator(originalGroup.getCreator())
                .currentEditor(originalGroup.getCurrentEditor())
                .createdTime(originalGroup.getCreatedTime())
                .updatedTime(originalGroup.getUpdatedTime())
                .build();
        // 保存草稿
        try {
            String originContent = objectMapper.writeValueAsString(originalGroup);
            String newContent = objectMapper.writeValueAsString(updatedGroup);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.SYSTEM_GROUP.name(),
                    CurrentUserContext.username(),
                    EditType.UPDATE.name(),
                    groupId.getId(),
                    originContent,
                    newContent,
                    Status.ENABLED.name(),
                    "更新系统分组"
            );
            log.info("更新系统分组草稿成功 groupId={}", groupId.getId());
        } catch (JsonProcessingException e) {
            log.error("更新系统分组草稿失败 groupId={}", groupId.getId(), e);
            throw new AppException("更新系统分组草稿失败");
        }

        return updatedGroup;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteGroupWithDraft(GroupId groupId, Long sessionId, String scopeId) {
        if (groupId == null) {
            throw new IllegalArgumentException("系统分组ID不能为空");
        }
        // 获取实体 - 需要先通过 findByGroupCode，但我们只有 groupId，所以需要增加 findById 方法
        // 先尝试查找实体
        List<SystemGroupEntity> allGroups = systemGroupRepository.findAll();
        SystemGroupEntity group = allGroups.stream()
                .filter(g -> g.getGroupId().getId().equals(groupId.getId()))
                .findFirst()
                .orElseThrow(() -> new AppException("系统分组不存在，ID: " + groupId.getId()));
        
        // 保存删除草稿
        try {
            String originContent = objectMapper.writeValueAsString(group);
            group.delete();
            String newContent = objectMapper.writeValueAsString(group);
            editDraftService.appendDraft(
                    sessionId,
                    scopeId,
                    BizType.SYSTEM_GROUP.name(),
                    CurrentUserContext.username(),
                    EditType.DELETE.name(),
                    groupId.getId(),
                    originContent,
                    newContent,
                    Status.ENABLED.name(),
                    "删除系统分组"
            );
            log.info("删除系统分组草稿成功 groupId={}", groupId.getId());

            return true;
        } catch (JsonProcessingException e) {
            log.error("删除系统分组草稿失败 groupId={}", groupId.getId(), e);
            throw new AppException("删除系统分组草稿失败");
        }
    }

    @Override
    public boolean occupyAtomic(GroupId groupId, String editor) {
        return systemGroupRepository.occupyAtomic(groupId, editor);
    }

    @Override
    public int clearEditor(Long groupId, String editor) {
        return systemGroupRepository.clearEditor(groupId, editor);
    }

    @Override
    public SystemGroupEntity findById(GroupId groupId) {
        if (groupId == null) {
            return null;
        }
        // 由于仓储接口中没有 findById 方法，需要通过 findAll 来查找
        List<SystemGroupEntity> allGroups = systemGroupRepository.findAll();
        return allGroups.stream()
                .filter(g -> g.getGroupId().getId().equals(groupId.getId()))
                .findFirst()
                .orElse(null);
    }

}
