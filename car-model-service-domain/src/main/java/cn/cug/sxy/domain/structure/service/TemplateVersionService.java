package cn.cug.sxy.domain.structure.service;

import cn.cug.sxy.domain.structure.adapter.repository.ITemplateActiveVersionRepository;
import cn.cug.sxy.domain.structure.adapter.repository.ITemplateNodeRepository;
import cn.cug.sxy.domain.structure.adapter.repository.ITemplateRepository;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateNodeEntity;
import cn.cug.sxy.domain.structure.model.entity.TemplateActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateCode;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;
import cn.cug.sxy.domain.structure.model.valobj.TemplateNodeId;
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
 * @Description 模板版本服务实现
 * @Author Auto
 */
@Slf4j
@Service
public class TemplateVersionService implements ITemplateVersionService {

    private final ITemplateRepository templateRepository;
    private final ITemplateNodeRepository templateNodeRepository;
    private final ITemplateActiveVersionRepository templateActiveVersionRepository;

    public TemplateVersionService(
            ITemplateRepository templateRepository,
            ITemplateNodeRepository templateNodeRepository,
            ITemplateActiveVersionRepository templateActiveVersionRepository) {
        this.templateRepository = templateRepository;
        this.templateNodeRepository = templateNodeRepository;
        this.templateActiveVersionRepository = templateActiveVersionRepository;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructureTemplateEntity createNewVersion(TemplateId sourceTemplateId, String creator) {
        // 查询源模板
        Optional<StructureTemplateEntity> sourceTemplateOpt = templateRepository.findById(sourceTemplateId);
        if (sourceTemplateOpt.isEmpty()) {
            throw new AppException("源模板不存在");
        }
        StructureTemplateEntity sourceTemplate = sourceTemplateOpt.get();
        TemplateCode templateCode = sourceTemplate.getTemplateCode();

        // 检查是否已存在DRAFT版本
        List<StructureTemplateEntity> allVersions = templateRepository.findByTemplateCode(templateCode);
        Optional<StructureTemplateEntity> draftVersionOpt = allVersions.stream()
                .filter(t -> t.getStatus() == Status.DRAFT)
                .findFirst();
        if (draftVersionOpt.isPresent()) {
            log.info("已存在DRAFT版本，返回该版本 templateCode={}, draftTemplateId={}",
                    templateCode.getCode(), draftVersionOpt.get().getId().getId());
            return draftVersionOpt.get();
        }

        // 生成新版本号
        String newVersion = generateNextVersion(templateCode);

        // 创建新版本模板（状态为DRAFT）
        StructureTemplateEntity newTemplate = StructureTemplateEntity.builder()
                .templateCode(templateCode)
                .templateName(sourceTemplate.getTemplateName())
                .templateDesc(sourceTemplate.getTemplateDesc())
                .version(newVersion)
                .status(Status.DRAFT)
                .creator(creator)
                .createdTime(java.time.LocalDateTime.now())
                .updatedTime(java.time.LocalDateTime.now())
                .build();
        templateRepository.save(newTemplate);

        // 全量复制节点树
        copyAllNodes(sourceTemplateId, newTemplate.getId(), creator);

        log.info("创建新版本成功 sourceTemplateId={}, newTemplateId={}, newVersion={}",
                sourceTemplateId.getId(), newTemplate.getId().getId(), newVersion);

        return newTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void activateVersion(TemplateId templateId) {
        // 查询要启用的模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        StructureTemplateEntity template = templateOpt.get();

        // 检查状态：不能是ENABLED（已经是启用状态），也不能是DELETED（已删除）
        if (template.getStatus() == Status.ENABLED) {
            throw new AppException("该版本已经是启用状态，无需重复启用");
        }
        if (template.getStatus() == Status.DELETED) {
            throw new AppException("不能启用已删除的版本");
        }

        TemplateCode templateCode = template.getTemplateCode();

        // 查询当前启用版本
        Optional<TemplateActiveVersionEntity> activeVersionOpt = templateActiveVersionRepository.findByTemplateCode(templateCode);
        if (activeVersionOpt.isPresent()) {
            // 将旧版本设为DISABLED
            TemplateActiveVersionEntity oldActiveVersion = activeVersionOpt.get();
            Optional<StructureTemplateEntity> oldTemplateOpt = templateRepository.findById(oldActiveVersion.getActiveTemplateId());
            if (oldTemplateOpt.isPresent()) {
                StructureTemplateEntity oldTemplate = oldTemplateOpt.get();
                oldTemplate.updateStatus(Status.DISABLED);
                templateRepository.update(oldTemplate);
            }
            // 更新映射表（会自动清理缓存）
            oldActiveVersion.updateActiveVersion(templateId, template.getVersion());
            templateActiveVersionRepository.update(oldActiveVersion);
        } else {
            // 如果没有映射记录，需要禁用所有其他ENABLED状态的版本（兼容旧数据）
            List<StructureTemplateEntity> allVersions = templateRepository.findByTemplateCode(templateCode);
            for (StructureTemplateEntity version : allVersions) {
                if (version.getStatus() == Status.ENABLED && !version.getId().equals(templateId)) {
                    version.updateStatus(Status.DISABLED);
                    templateRepository.update(version);
                    log.info("禁用旧版本 templateId={}, version={}", version.getId().getId(), version.getVersion());
                }
            }
            // 创建新的映射记录（会自动清理缓存）
            TemplateActiveVersionEntity newActiveVersion = TemplateActiveVersionEntity.create(
                    templateCode, templateId, template.getVersion(), template.getCreator());
            templateActiveVersionRepository.save(newActiveVersion);
        }

        // 将新版本设为ENABLED（会自动清理缓存）
        template.updateStatus(Status.ENABLED);
        templateRepository.update(template);

        log.info("启用版本成功 templateId={}, version={}", templateId.getId(), template.getVersion());
    }

    @Override
    public Optional<StructureTemplateEntity> findActiveVersionByCode(TemplateCode templateCode) {
        // 查询映射表
        Optional<TemplateActiveVersionEntity> activeVersionOpt = templateActiveVersionRepository.findByTemplateCode(templateCode);
        if (activeVersionOpt.isPresent()) {
            TemplateActiveVersionEntity activeVersion = activeVersionOpt.get();
            return templateRepository.findById(activeVersion.getActiveTemplateId());
        }

        // 兼容旧数据：如果没有映射表记录，查询最新版本
        Optional<StructureTemplateEntity> latestVersionOpt = templateRepository.findLatestVersionByCode(templateCode);
        if (latestVersionOpt.isPresent()) {
            StructureTemplateEntity latestVersion = latestVersionOpt.get();
            // 如果最新版本是ENABLED状态，返回它
            if (latestVersion.getStatus() == Status.ENABLED) {
                return Optional.of(latestVersion);
            }
        }

        return Optional.empty();
    }

    @Override
    public List<StructureTemplateEntity> findAllVersionsByCode(TemplateCode templateCode) {
        return templateRepository.findByTemplateCode(templateCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void disableVersion(TemplateId templateId) {
        // 查询要禁用的模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        StructureTemplateEntity template = templateOpt.get();

        // 检查是否是当前启用版本
        if (isActiveVersion(templateId)) {
            throw new AppException("不能禁用当前启用版本，请先启用其他版本");
        }

        // 禁用版本
        template.updateStatus(Status.DISABLED);
        templateRepository.update(template);

        log.info("禁用版本成功 templateId={}, version={}", templateId.getId(), template.getVersion());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteVersion(TemplateId templateId) {
        // 查询要删除的模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        StructureTemplateEntity template = templateOpt.get();

        // 检查是否是当前启用版本
        if (isActiveVersion(templateId)) {
            throw new AppException("不能删除当前启用版本，请先启用其他版本");
        }

        // 删除版本（标记删除）
        template.updateStatus(Status.DELETED);
        templateRepository.update(template);

        log.info("删除版本成功 templateId={}, version={}", templateId.getId(), template.getVersion());
    }

    @Override
    public boolean isActiveVersion(TemplateId templateId) {
        // 查询模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            return false;
        }
        StructureTemplateEntity template = templateOpt.get();

        // 查询当前启用版本
        Optional<TemplateActiveVersionEntity> activeVersionOpt = templateActiveVersionRepository.findByTemplateCode(template.getTemplateCode());
        if (activeVersionOpt.isPresent()) {
            TemplateActiveVersionEntity activeVersion = activeVersionOpt.get();
            return activeVersion.getActiveTemplateId().equals(templateId);
        }

        // 兼容旧数据：如果没有映射表记录，检查状态是否为ENABLED
        return template.getStatus() == Status.ENABLED;
    }

    @Override
    public String generateNextVersion(TemplateCode templateCode) {
        // 查询所有版本
        List<StructureTemplateEntity> allVersions = templateRepository.findByTemplateCode(templateCode);
        if (CollectionUtils.isEmpty(allVersions)) {
            return "1.0.0";
        }

        // 提取所有版本号并排序
        List<String> versions = allVersions.stream()
                .map(StructureTemplateEntity::getVersion)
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
    private void copyAllNodes(TemplateId sourceTemplateId, TemplateId targetTemplateId, String creator) {
        // 查询源模板的所有节点（包括所有状态的节点）
        List<StructureTemplateNodeEntity> sourceNodes = templateNodeRepository.findByTemplateId(sourceTemplateId);
        if (CollectionUtils.isEmpty(sourceNodes)) {
            return;
        }

        // 构建节点ID映射关系（旧ID -> 新节点）
        Map<TemplateNodeId, StructureTemplateNodeEntity> oldToNewNodeMap = new HashMap<>();

        // 先复制所有根节点
        List<StructureTemplateNodeEntity> rootNodes = sourceNodes.stream()
                .filter(node -> node.getParentId() == null)
                .toList();
        for (StructureTemplateNodeEntity rootNode : rootNodes) {
            StructureTemplateNodeEntity newRootNode = StructureTemplateNodeEntity.createRoot(
                    targetTemplateId,
                    rootNode.getNodeType(),
                    rootNode.getOriginId(),
                    rootNode.getNodeCode(),
                    rootNode.getNodeName(),
                    rootNode.getNodeNameEn(),
                    rootNode.getSortOrder(),
                    creator
            );
            templateNodeRepository.save(newRootNode);
            // 设置根节点路径和层级
            if (newRootNode.getId() != null) {
                String nodePath = String.valueOf(newRootNode.getId().getId());
                newRootNode.updatePathAndLevel(nodePath, 0);
                templateNodeRepository.update(newRootNode);
            }
            oldToNewNodeMap.put(rootNode.getId(), newRootNode);
        }

        // 按层次复制子节点
        boolean hasNewNodes = true;
        Set<TemplateNodeId> processedNodeIds = rootNodes.stream()
                .map(StructureTemplateNodeEntity::getId)
                .collect(Collectors.toSet());
        while (hasNewNodes) {
            hasNewNodes = false;
            for (StructureTemplateNodeEntity sourceNode : sourceNodes) {
                // 跳过已处理的节点
                if (processedNodeIds.contains(sourceNode.getId())) {
                    continue;
                }
                // 如果父节点已处理，则可以处理当前节点
                TemplateNodeId parentId = sourceNode.getParentId();
                if (parentId != null && processedNodeIds.contains(parentId)) {
                    // 获取新的父节点
                    StructureTemplateNodeEntity newParentNode = oldToNewNodeMap.get(parentId);
                    // 创建新节点
                    StructureTemplateNodeEntity newNode = StructureTemplateNodeEntity.createChild(
                            targetTemplateId,
                            newParentNode.getId(),
                            sourceNode.getNodeType(),
                            sourceNode.getOriginId(),
                            sourceNode.getNodeCode(),
                            sourceNode.getNodeName(),
                            sourceNode.getNodeNameEn(),
                            sourceNode.getSortOrder(),
                            creator
                    );
                    templateNodeRepository.save(newNode);
                    // 设置子节点路径和层级
                    if (newNode.getId() != null) {
                        String parentPath = newParentNode.getNodePath();
                        String nodePath = parentPath + "-" + newNode.getId().getId();
                        int nodeLevel = newParentNode.getNodeLevel() + 1;
                        newNode.updatePathAndLevel(nodePath, nodeLevel);
                        templateNodeRepository.update(newNode);
                    }
                    oldToNewNodeMap.put(sourceNode.getId(), newNode);
                    processedNodeIds.add(sourceNode.getId());
                    hasNewNodes = true;
                }
            }
        }

        log.info("全量复制节点树完成 sourceTemplateId={}, targetTemplateId={}, 节点数={}",
                sourceTemplateId.getId(), targetTemplateId.getId(), sourceNodes.size());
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

