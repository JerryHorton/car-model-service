package cn.cug.sxy.domain.structure.service;

import cn.cug.sxy.domain.structure.adapter.repository.IInstanceActiveVersionRepository;
import cn.cug.sxy.domain.structure.adapter.repository.IInstanceNodeRepository;
import cn.cug.sxy.domain.structure.adapter.repository.IInstanceRepository;
import cn.cug.sxy.domain.structure.model.entity.InstanceActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureInstanceEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureInstanceNodeEntity;
import cn.cug.sxy.domain.structure.model.valobj.InstanceCode;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;
import cn.cug.sxy.domain.structure.model.valobj.InstanceNodeId;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例版本服务实现
 * @Author Auto
 */
@Slf4j
@Service
public class InstanceVersionService implements IInstanceVersionService {

    private final IInstanceRepository instanceRepository;
    private final IInstanceNodeRepository instanceNodeRepository;
    private final IInstanceActiveVersionRepository instanceActiveVersionRepository;

    public InstanceVersionService(
            IInstanceRepository instanceRepository,
            IInstanceNodeRepository instanceNodeRepository,
            IInstanceActiveVersionRepository instanceActiveVersionRepository) {
        this.instanceRepository = instanceRepository;
        this.instanceNodeRepository = instanceNodeRepository;
        this.instanceActiveVersionRepository = instanceActiveVersionRepository;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructureInstanceEntity createNewVersion(InstanceId sourceInstanceId, String creator) {
        // 查询源实例
        Optional<StructureInstanceEntity> sourceInstanceOpt = instanceRepository.findById(sourceInstanceId);
        if (sourceInstanceOpt.isEmpty()) {
            throw new AppException("源实例不存在");
        }
        StructureInstanceEntity sourceInstance = sourceInstanceOpt.get();
        InstanceCode instanceCode = sourceInstance.getInstanceCode();

        // 检查是否已存在DRAFT版本
        List<StructureInstanceEntity> allVersions = instanceRepository.findByInstanceCode(instanceCode);
        Optional<StructureInstanceEntity> draftVersionOpt = allVersions.stream()
                .filter(i -> i.getStatus() == Status.DRAFT)
                .findFirst();
        if (draftVersionOpt.isPresent()) {
            log.info("已存在DRAFT版本，返回该版本 instanceCode={}, draftInstanceId={}",
                    instanceCode.getCode(), draftVersionOpt.get().getId().getId());
            return draftVersionOpt.get();
        }

        // 生成新版本号
        String newVersion = generateNextVersion(instanceCode);

        // 创建新版本实例（状态为DRAFT）
        StructureInstanceEntity newInstance = StructureInstanceEntity.builder()
                .instanceCode(instanceCode)
                .instanceName(sourceInstance.getInstanceName())
                .instanceDesc(sourceInstance.getInstanceDesc())
                .seriesId(sourceInstance.getSeriesId())
                .modelId(sourceInstance.getModelId())
                .version(newVersion)
                .status(Status.DRAFT)
                .isPublished(false)
                .creator(creator)
                .createdTime(java.time.LocalDateTime.now())
                .updatedTime(java.time.LocalDateTime.now())
                .build();
        instanceRepository.save(newInstance);

        // 全量复制节点树
        copyAllNodes(sourceInstanceId, newInstance.getId(), creator);

        log.info("创建新版本成功 sourceInstanceId={}, newInstanceId={}, newVersion={}",
                sourceInstanceId.getId(), newInstance.getId().getId(), newVersion);

        return newInstance;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void activateVersion(InstanceId instanceId) {
        // 查询要启用的实例
        Optional<StructureInstanceEntity> instanceOpt = instanceRepository.findById(instanceId);
        if (instanceOpt.isEmpty()) {
            throw new AppException("实例不存在");
        }
        StructureInstanceEntity instance = instanceOpt.get();

        // 检查状态：不能是ENABLED（已经是启用状态），也不能是DELETED（已删除）
        if (instance.getStatus() == Status.ENABLED) {
            throw new AppException("该版本已经是启用状态，无需重复启用");
        }
        if (instance.getStatus() == Status.DELETED) {
            throw new AppException("不能启用已删除的版本");
        }

        InstanceCode instanceCode = instance.getInstanceCode();

        // 查询当前启用版本
        Optional<InstanceActiveVersionEntity> activeVersionOpt = instanceActiveVersionRepository.findByInstanceCode(instanceCode);
        if (activeVersionOpt.isPresent()) {
            // 将旧版本设为DISABLED
            InstanceActiveVersionEntity oldActiveVersion = activeVersionOpt.get();
            Optional<StructureInstanceEntity> oldInstanceOpt = instanceRepository.findById(oldActiveVersion.getActiveInstanceId());
            if (oldInstanceOpt.isPresent()) {
                StructureInstanceEntity oldInstance = oldInstanceOpt.get();
                oldInstance.updateStatus(Status.DISABLED);
                instanceRepository.update(oldInstance);
            }
            // 更新映射表
            oldActiveVersion.updateActiveVersion(instanceId, instance.getVersion());
            instanceActiveVersionRepository.update(oldActiveVersion);
        } else {
            // 如果没有映射记录，需要禁用所有其他ENABLED状态的版本（兼容旧数据）
            List<StructureInstanceEntity> allVersions = instanceRepository.findByInstanceCode(instanceCode);
            for (StructureInstanceEntity version : allVersions) {
                if (version.getStatus() == Status.ENABLED && !version.getId().equals(instanceId)) {
                    version.updateStatus(Status.DISABLED);
                    instanceRepository.update(version);
                    log.info("禁用旧版本 instanceId={}, version={}", version.getId().getId(), version.getVersion());
                }
            }
            // 创建新的映射记录
            InstanceActiveVersionEntity newActiveVersion = InstanceActiveVersionEntity.create(
                    instanceCode, instanceId, instance.getVersion(), instance.getCreator());
            instanceActiveVersionRepository.save(newActiveVersion);
        }

        // 将新版本设为ENABLED
        instance.updateStatus(Status.ENABLED);
        instanceRepository.update(instance);

        log.info("启用版本成功 instanceId={}, version={}", instanceId.getId(), instance.getVersion());
    }

    @Override
    public Optional<StructureInstanceEntity> findActiveVersionByCode(InstanceCode instanceCode) {
        // 查询映射表
        Optional<InstanceActiveVersionEntity> activeVersionOpt = instanceActiveVersionRepository.findByInstanceCode(instanceCode);
        if (activeVersionOpt.isPresent()) {
            InstanceActiveVersionEntity activeVersion = activeVersionOpt.get();
            return instanceRepository.findById(activeVersion.getActiveInstanceId());
        }

        // 兼容旧数据：如果没有映射表记录，查询最新版本
        List<StructureInstanceEntity> allVersions = instanceRepository.findByInstanceCode(instanceCode);
        if (!CollectionUtils.isEmpty(allVersions)) {
            // 按版本号排序，获取最新版本
            Optional<StructureInstanceEntity> latestVersionOpt = allVersions.stream()
                    .filter(v -> v.getStatus() == Status.ENABLED)
                    .max(Comparator.comparing(StructureInstanceEntity::getVersion));
            if (latestVersionOpt.isPresent()) {
                return latestVersionOpt;
            }
        }

        return Optional.empty();
    }

    @Override
    public List<StructureInstanceEntity> findAllVersionsByCode(InstanceCode instanceCode) {
        return instanceRepository.findByInstanceCode(instanceCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableVersion(InstanceId instanceId) {
        // 查询要禁用的实例
        Optional<StructureInstanceEntity> instanceOpt = instanceRepository.findById(instanceId);
        if (instanceOpt.isEmpty()) {
            throw new AppException("实例不存在");
        }
        StructureInstanceEntity instance = instanceOpt.get();

        // 检查是否是当前启用版本
        if (isActiveVersion(instanceId)) {
            throw new AppException("不能禁用当前启用版本，请先启用其他版本");
        }

        // 禁用版本
        instance.updateStatus(Status.DISABLED);
        instanceRepository.update(instance);

        log.info("禁用版本成功 instanceId={}, version={}", instanceId.getId(), instance.getVersion());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteVersion(InstanceId instanceId) {
        // 查询要删除的实例
        Optional<StructureInstanceEntity> instanceOpt = instanceRepository.findById(instanceId);
        if (instanceOpt.isEmpty()) {
            throw new AppException("实例不存在");
        }
        StructureInstanceEntity instance = instanceOpt.get();

        // 检查是否是当前启用版本
        if (isActiveVersion(instanceId)) {
            throw new AppException("不能删除当前启用版本，请先启用其他版本");
        }

        // 删除版本（标记删除）
        instance.updateStatus(Status.DELETED);
        instanceRepository.update(instance);

        log.info("删除版本成功 instanceId={}, version={}", instanceId.getId(), instance.getVersion());
    }

    @Override
    public boolean isActiveVersion(InstanceId instanceId) {
        // 查询实例
        Optional<StructureInstanceEntity> instanceOpt = instanceRepository.findById(instanceId);
        if (instanceOpt.isEmpty()) {
            return false;
        }
        StructureInstanceEntity instance = instanceOpt.get();

        // 查询当前启用版本
        Optional<InstanceActiveVersionEntity> activeVersionOpt = instanceActiveVersionRepository.findByInstanceCode(instance.getInstanceCode());
        if (activeVersionOpt.isPresent()) {
            InstanceActiveVersionEntity activeVersion = activeVersionOpt.get();
            return activeVersion.getActiveInstanceId().equals(instanceId);
        }

        // 兼容旧数据：如果没有映射表记录，检查状态是否为ENABLED
        return instance.getStatus() == Status.ENABLED;
    }

    @Override
    public String generateNextVersion(InstanceCode instanceCode) {
        // 查询所有版本
        List<StructureInstanceEntity> allVersions = instanceRepository.findByInstanceCode(instanceCode);
        if (CollectionUtils.isEmpty(allVersions)) {
            return "1.0.0";
        }

        // 提取所有版本号并排序
        List<String> versions = allVersions.stream()
                .map(StructureInstanceEntity::getVersion)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());

        // 解析版本号（支持 x.y.z 格式）
        List<VersionNumber> versionNumbers = versions.stream()
                .map(this::parseVersion)
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(VersionNumber::getMajor)
                        .thenComparingInt(VersionNumber::getMinor)
                        .thenComparingInt(VersionNumber::getPatch))
                .collect(Collectors.toList());

        if (versionNumbers.isEmpty()) {
            return "1.0.0";
        }

        // 获取最大版本号并递增
        VersionNumber maxVersion = versionNumbers.get(versionNumbers.size() - 1);
        return String.format("%d.%d.%d", maxVersion.getMajor(), maxVersion.getMinor(), maxVersion.getPatch() + 1);
    }

    /**
     * 解析版本号（支持 x.y.z 格式）
     */
    private VersionNumber parseVersion(String version) {
        if (version == null || version.trim().isEmpty()) {
            return null;
        }
        try {
            String[] parts = version.split("\\.");
            if (parts.length >= 3) {
                return new VersionNumber(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        Integer.parseInt(parts[2])
                );
            } else if (parts.length == 2) {
                return new VersionNumber(
                        Integer.parseInt(parts[0]),
                        Integer.parseInt(parts[1]),
                        0
                );
            } else if (parts.length == 1) {
                return new VersionNumber(
                        Integer.parseInt(parts[0]),
                        0,
                        0
                );
            }
        } catch (NumberFormatException e) {
            log.warn("无法解析版本号: {}", version);
        }
        return null;
    }

    /**
     * 全量复制节点树
     */
    private void copyAllNodes(InstanceId sourceInstanceId, InstanceId targetInstanceId, String creator) {
        // 查询源实例的所有节点（包括所有状态的节点）
        List<StructureInstanceNodeEntity> sourceNodes = instanceNodeRepository.findByInstanceId(sourceInstanceId);
        if (CollectionUtils.isEmpty(sourceNodes)) {
            return;
        }

        // 构建节点ID映射关系（旧ID -> 新节点）
        Map<InstanceNodeId, StructureInstanceNodeEntity> oldToNewNodeMap = new HashMap<>();

        // 先复制所有根节点
        List<StructureInstanceNodeEntity> rootNodes = sourceNodes.stream()
                .filter(node -> node.getParentId() == null)
                .toList();
        for (StructureInstanceNodeEntity rootNode : rootNodes) {
            StructureInstanceNodeEntity newRootNode = StructureInstanceNodeEntity.createRoot(
                    targetInstanceId,
                    rootNode.getNodeType(),
                    rootNode.getNodeCode(),
                    rootNode.getNodeName(),
                    rootNode.getNodeNameEn(),
                    rootNode.getSortOrder(),
                    creator
            );
            // 复制特定类型的ID
            newRootNode.setCategoryId(rootNode.getCategoryId());
            newRootNode.setGroupId(rootNode.getGroupId());
            newRootNode.setUsageId(rootNode.getUsageId());
            instanceNodeRepository.save(newRootNode);
            // 设置根节点路径和层级
            if (newRootNode.getId() != null) {
                String nodePath = String.valueOf(newRootNode.getId().getId());
                newRootNode.updatePathAndLevel(nodePath, 0);
                instanceNodeRepository.update(newRootNode);
            }
            oldToNewNodeMap.put(rootNode.getId(), newRootNode);
        }

        // 按层次复制子节点
        boolean hasNewNodes = true;
        Set<InstanceNodeId> processedNodeIds = rootNodes.stream()
                .map(StructureInstanceNodeEntity::getId)
                .collect(Collectors.toSet());
        while (hasNewNodes) {
            hasNewNodes = false;
            for (StructureInstanceNodeEntity sourceNode : sourceNodes) {
                // 跳过已处理的节点
                if (processedNodeIds.contains(sourceNode.getId())) {
                    continue;
                }
                // 如果父节点已处理，则可以处理当前节点
                InstanceNodeId parentId = sourceNode.getParentId();
                if (parentId != null && processedNodeIds.contains(parentId)) {
                    // 获取新的父节点
                    StructureInstanceNodeEntity newParentNode = oldToNewNodeMap.get(parentId);
                    // 创建新节点
                    StructureInstanceNodeEntity newNode = StructureInstanceNodeEntity.createChild(
                            targetInstanceId,
                            newParentNode.getId(),
                            sourceNode.getNodeType(),
                            sourceNode.getNodeCode(),
                            sourceNode.getNodeName(),
                            sourceNode.getNodeNameEn(),
                            sourceNode.getSortOrder(),
                            creator
                    );
                    // 复制特定类型的ID
                    newNode.setCategoryId(sourceNode.getCategoryId());
                    newNode.setGroupId(sourceNode.getGroupId());
                    newNode.setUsageId(sourceNode.getUsageId());
                    instanceNodeRepository.save(newNode);
                    // 设置子节点路径和层级
                    if (newNode.getId() != null) {
                        String parentPath = newParentNode.getNodePath();
                        String nodePath = parentPath + "-" + newNode.getId().getId();
                        int nodeLevel = newParentNode.getNodeLevel() + 1;
                        newNode.updatePathAndLevel(nodePath, nodeLevel);
                        instanceNodeRepository.update(newNode);
                    }
                    oldToNewNodeMap.put(sourceNode.getId(), newNode);
                    processedNodeIds.add(sourceNode.getId());
                    hasNewNodes = true;
                }
            }
        }

        log.info("全量复制节点树完成 sourceInstanceId={}, targetInstanceId={}, 节点数={}",
                sourceInstanceId.getId(), targetInstanceId.getId(), sourceNodes.size());
    }

    /**
     * 版本号内部类
     */
    private static class VersionNumber {
        private final int major;
        private final int minor;
        private final int patch;

        public VersionNumber(int major, int minor, int patch) {
            this.major = major;
            this.minor = minor;
            this.patch = patch;
        }

        public int getMajor() {
            return major;
        }

        public int getMinor() {
            return minor;
        }

        public int getPatch() {
            return patch;
        }
    }

}

