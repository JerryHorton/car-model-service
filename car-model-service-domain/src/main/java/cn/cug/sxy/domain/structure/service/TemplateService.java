package cn.cug.sxy.domain.structure.service;

import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.draft.service.DraftOperationTemplate;
import cn.cug.sxy.domain.draft.service.IEditDraftService;
import cn.cug.sxy.domain.structure.adapter.repository.ITemplateNodeRepository;
import cn.cug.sxy.domain.structure.adapter.repository.ITemplateRepository;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateNodeEntity;
import cn.cug.sxy.domain.structure.model.valobj.*;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import com.alibaba.fastjson2.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import com.alibaba.fastjson2.JSON;

import java.util.*;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/7/28 18:33
 * @Description 车型结构树模板服务实现
 * @Author jerryhotton
 */

@Slf4j
@Service
public class TemplateService implements ITemplateService {

    private final ITemplateRepository templateRepository;
    private final ITemplateNodeRepository templateNodeRepository;
    private final DraftOperationTemplate draftOperationTemplate;
    private final IEditDraftService editDraftService;

    public TemplateService(
            ITemplateRepository templateRepository,
            ITemplateNodeRepository templateNodeRepository,
            DraftOperationTemplate draftOperationTemplate,
            IEditDraftService editDraftService) {
        this.templateRepository = templateRepository;
        this.templateNodeRepository = templateNodeRepository;
        this.draftOperationTemplate = draftOperationTemplate;
        this.editDraftService = editDraftService;
    }

    @Override
    public StructureTemplateEntity createTemplate(TemplateCode templateCode, String templateName,
                                                  String templateDesc, String version, String creator) {
        // 参数校验
        if (templateCode == null) {
            throw new IllegalArgumentException("模板编码不能为空");
        }
        if (StringUtils.isBlank(templateName)) {
            throw new IllegalArgumentException("模板名称不能为空");
        }
        if (StringUtils.isBlank(version)) {
            throw new IllegalArgumentException("模板版本不能为空");
        }
        if (StringUtils.isBlank(creator)) {
            throw new IllegalArgumentException("创建者不能为空");
        }
        // 检查编码是否已存在
        if (templateRepository.existsByCode(templateCode)) {
            // 如果编码存在，检查编码和版本的组合是否存在
            if (templateRepository.existsByCodeAndVersion(templateCode, version)) {
                throw new AppException(
                        String.format("模板编码[%s]和版本[%s]的组合已存在", templateCode.getCode(), version));
            }
        }
        // 创建模板实体
        StructureTemplateEntity template = StructureTemplateEntity.create(
                templateCode, templateName, templateDesc, version, creator);
        // 保存到仓储
        templateRepository.save(template);

        return template;
    }

    @Override
    public boolean updateTemplateInfo(TemplateId templateId, String templateName, String templateDesc) {
        // 参数校验
        if (templateId == null) {
            throw new IllegalArgumentException("模板ID不能为空");
        }
        // 查询模板是否存在
        Optional<StructureTemplateEntity> optionalTemplate = templateRepository.findById(templateId);
        if (optionalTemplate.isEmpty()) {
            return false;
        }
        StructureTemplateEntity template = optionalTemplate.get();
        // 更新模板信息
        template.update(templateName, template.getVersion());
        // 保存更新
        int result = templateRepository.update(template);

        return result > 0;
    }

    @Override
    public StructureTemplateEntity createNewVersionWithNodes(TemplateId sourceTemplateId, String newVersion, String creator) {
        // 查询源模板
        Optional<StructureTemplateEntity> sourceTemplateOpt = templateRepository.findById(sourceTemplateId);
        if (sourceTemplateOpt.isEmpty()) {
            throw new AppException("源模板不存在");
        }
        StructureTemplateEntity sourceTemplate = sourceTemplateOpt.get();
        TemplateCode templateCode = sourceTemplate.getTemplateCode();
        // 检查新版本是否已存在
        if (templateRepository.existsByCodeAndVersion(templateCode, newVersion)) {
            throw new AppException(
                    String.format("模板编码[%s]和版本[%s]的组合已存在", templateCode.getCode(), newVersion));
        }
        // 创建新版本模板
        StructureTemplateEntity newTemplate = StructureTemplateEntity.create(
                templateCode, sourceTemplate.getTemplateName(), sourceTemplate.getTemplateDesc(), newVersion, creator);
        templateRepository.save(newTemplate);
        // 复制节点结构
        copyNodeStructure(sourceTemplateId, newTemplate.getId(), creator);

        return newTemplate;
    }

    @Override
    public StructureTemplateNodeEntity addNode(TemplateId templateId, TemplateNodeId parentNodeId,
                                               String nodeName, String nodeNameEn, String nodeTypeStr,
                                               Long originId, Integer sortOrder, String creator) {
        // 转换节点类型
        NodeType nodeType;
        try {
            nodeType = NodeType.fromCode(nodeTypeStr);
        } catch (IllegalArgumentException e) {
            throw new AppException("无效的节点类型: " + nodeTypeStr);
        }
        // 检查模板是否存在
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        StructureTemplateNodeEntity node;
        // 处理根节点
        if (parentNodeId == null) {
            // 生成节点编码
            String nodeCode = generateNodeCode(nodeType);
            // 创建根节点
            node = StructureTemplateNodeEntity.createRoot(
                    templateId, nodeType, originId, nodeCode, nodeName, nodeNameEn, sortOrder, creator);
            // 保存节点
            templateNodeRepository.save(node);
            // 设置根节点路径和层级
            if (node.getId() != null) {
                String nodePath = String.valueOf(node.getId().getId());
                node.updatePathAndLevel(nodePath, 0);
                templateNodeRepository.update(node);
            }
        } else {
            // 查询父节点
            Optional<StructureTemplateNodeEntity> parentNodeOpt = templateNodeRepository.findById(parentNodeId);
            if (parentNodeOpt.isEmpty()) {
                throw new AppException("父节点不存在");
            }
            StructureTemplateNodeEntity parentNode = parentNodeOpt.get();
            // 生成节点编码
            String nodeCode = generateNodeCode(nodeType);
            // 创建子节点
            node = StructureTemplateNodeEntity.createChild(
                    templateId, parentNodeId, nodeType, originId, nodeCode, nodeName, nodeNameEn, sortOrder, creator);
            // 保存节点
            templateNodeRepository.save(node);
            // 设置子节点路径和层级
            if (node.getId() != null) {
                String parentPath = parentNode.getNodePath();
                String nodePath = parentPath + "-" + node.getId().getId();
                int nodeLevel = parentNode.getNodeLevel() + 1;
                node.updatePathAndLevel(nodePath, nodeLevel);
                templateNodeRepository.update(node);
            }
        }

        return node;
    }

    @Override
    public boolean updateNodeInfo(TemplateNodeId nodeId, String nodeName, String nodeNameEn, Integer sortOrder) {
        if (nodeId == null) {
            throw new IllegalArgumentException("节点ID不能为空");
        }
        if (StringUtils.isBlank(nodeName)) {
            throw new IllegalArgumentException("节点名称不能为空");
        }
        // 查询节点
        Optional<StructureTemplateNodeEntity> nodeOpt = templateNodeRepository.findById(nodeId);
        if (nodeOpt.isEmpty()) {
            return false;
        }
        StructureTemplateNodeEntity node = nodeOpt.get();
        // 更新节点信息
        node.update(nodeName, nodeNameEn, sortOrder);
        // 保存更新
        int result = templateNodeRepository.update(node);

        return result > 0;
    }

    @Override
    public boolean moveNode(TemplateNodeId nodeId, TemplateNodeId newParentId, Integer sortOrder) {
        if (nodeId == null) {
            throw new IllegalArgumentException("节点ID不能为空");
        }
        // 查询节点
        Optional<StructureTemplateNodeEntity> nodeOpt = templateNodeRepository.findById(nodeId);
        if (nodeOpt.isEmpty()) {
            throw new AppException("节点不存在");
        }
        StructureTemplateNodeEntity node = nodeOpt.get();
        String oldPath = node.getNodePath();
        TemplateNodeId oldParentId = node.getParentId();
        if ((newParentId == null && oldParentId == null) ||
                (newParentId != null && newParentId.equals(oldParentId))) {
            return adjustNodeOrder(node, sortOrder);
        }
        // 如果指定了新父节点，确保它存在
        if (newParentId != null) {
            Optional<StructureTemplateNodeEntity> parentNodeOpt = templateNodeRepository.findById(newParentId);
            if (parentNodeOpt.isEmpty()) {
                throw new AppException("新父节点不存在");
            }
            StructureTemplateNodeEntity parentNode = parentNodeOpt.get();
            // 确保不会形成循环引用
            if (parentNode.getNodePath() != null && parentNode.getNodePath().contains("-" + nodeId.getId() + "-")) {
                throw new AppException("不能将节点移动到其子节点下，会形成循环引用");
            }
            // 更新父节点引用
            int result = templateNodeRepository.updateParentId(nodeId, newParentId);
            if (result <= 0) {
                return false;
            }
            // 更新节点路径和层级
            String newPath = parentNode.getNodePath() + "-" + nodeId.getId();
            int newLevel = parentNode.getNodeLevel() + 1;
            node.updatePathAndLevel(newPath, newLevel);
            templateNodeRepository.update(node);
            // 更新所有子节点的路径和层级
            updateSubtreePathAndLevel(oldPath, newPath, node.getNodeLevel(), newLevel);
        } else {
            // 移动为根节点
            int result = templateNodeRepository.updateParentId(nodeId, null);
            if (result <= 0) {
                return false;
            }
            // 更新节点路径和层级
            String newPath = String.valueOf(nodeId.getId());
            node.updatePathAndLevel(newPath, 0);
            templateNodeRepository.update(node);
            // 更新所有子节点的路径和层级
            updateSubtreePathAndLevel(oldPath, newPath, node.getNodeLevel(), 0);
        }
        // 调整排序
        return adjustNodeOrder(node, sortOrder);
    }

    @Override
    public Map<String, Object> getTemplateWithFullTree(TemplateId templateId) {
        // 参数校验
        if (templateId == null) {
            throw new IllegalArgumentException("模板ID不能为空");
        }
        // 查询模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        // 查询模板的所有节点
        List<StructureTemplateNodeEntity> nodes = templateNodeRepository.findByTemplateId(templateId);
        // 构建返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("template", templateOpt.get());
        result.put("nodes", nodes);

        return result;
    }

    @Override
    public Map<String, Object> getTemplateWithFullTreeByCodeAndVersion(TemplateCode templateCode, String version) {
        if (templateCode == null) {
            throw new IllegalArgumentException("模板编码不能为空");
        }
        if (StringUtils.isBlank(version)) {
            throw new IllegalArgumentException("版本号不能为空");
        }
        // 查询模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findByTemplateCodeAndVersion(templateCode, version);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        StructureTemplateEntity template = templateOpt.get();
        // 获取模板和树结构
        return getTemplateWithFullTree(template.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteTemplateWithAllNodes(TemplateId templateId) {
        // 参数校验
        if (templateId == null) {
            throw new IllegalArgumentException("模板ID不能为空");
        }
        // 先删除所有节点
        int deleteCount = templateNodeRepository.deleteByTemplateId(templateId);
        // 再删除模板
        int result = templateRepository.deleteById(templateId);

        return result > 0 && deleteCount > 0;
    }

    @Override
    public Map<String, Object> validateTemplateStructure(TemplateId templateId) {
        if (templateId == null) {
            throw new IllegalArgumentException("模板ID不能为空");
        }
        // 查询模板
        Optional<StructureTemplateEntity> templateOpt = templateRepository.findById(templateId);
        if (templateOpt.isEmpty()) {
            throw new AppException("模板不存在");
        }
        // 查询模板的所有节点
        List<StructureTemplateNodeEntity> nodes = templateNodeRepository.findByTemplateId(templateId);
        // 校验结果
        Map<String, Object> result = new HashMap<>();
        List<String> issues = new ArrayList<>();
        // 校验逻辑
        if (nodes.isEmpty()) {
            issues.add("模板没有任何节点");
            result.put("valid", false);
        } else {
            // 检查是否有根节点
            long rootNodeCount = nodes.stream()
                    .filter(node -> node.getParentId() == null)
                    .count();
            if (rootNodeCount == 0) {
                issues.add("模板没有根节点");
                result.put("valid", false);
            } else {
                // 检查节点引用的完整性
                Set<TemplateNodeId> allNodeIds = nodes.stream()
                        .map(StructureTemplateNodeEntity::getId)
                        .collect(Collectors.toSet());
                Set<TemplateNodeId> allParentIds = nodes.stream()
                        .map(StructureTemplateNodeEntity::getParentId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet());
                // 检查所有父节点ID是否都存在于节点ID集合中
                boolean allParentsExist = allNodeIds.containsAll(allParentIds);
                if (!allParentsExist) {
                    issues.add("存在引用了不存在节点的父节点ID");
                    result.put("valid", false);
                } else {
                    // 检查是否有循环引用
                    boolean hasCycle = checkCyclicReference(nodes);
                    if (hasCycle) {
                        issues.add("节点之间存在循环引用");
                        result.put("valid", false);
                    } else {
                        result.put("valid", true);
                    }
                }
            }
        }
        result.put("issues", issues);

        return result;
    }

    @Override
    public List<StructureTemplateEntity> findTemplates(TemplateCode templateCode, Status status, String nameKeyword) {
        return templateRepository.findTemplates(templateCode, status, nameKeyword);
    }

    @Override
    public StructureTemplatePageVO findTemplates(TemplateCode templateCode, Status status, String nameKeyword, int pageNo, int pageSize) {
        return templateRepository.findTemplates(templateCode, status, nameKeyword, pageNo, pageSize);
    }

    @Override
    public int deleteNodeAndChildren(TemplateNodeId nodeId) {
        // 参数校验
        if (nodeId == null) {
            throw new IllegalArgumentException("节点ID不能为空");
        }
        // 删除节点及其子节点
        return templateNodeRepository.deleteSubTree(nodeId);
    }

    @Override
    public boolean enableTemplate(TemplateId templateId) {
        // 参数校验
        if (templateId == null) {
            throw new IllegalArgumentException("模板ID不能为空");
        }
        // 更新状态
        int result = templateRepository.updateStatus(templateId, Status.ENABLED);

        return result > 0;
    }

    @Override
    public boolean disableTemplate(TemplateId templateId) {
        // 参数校验
        if (templateId == null) {
            throw new IllegalArgumentException("模板ID不能为空");
        }

        // 更新状态
        int result = templateRepository.updateStatus(templateId, Status.DISABLED);

        return result > 0;
    }

    @Override
    public StructureTemplateEntity findTemplateById(TemplateId templateId) {
        if (templateId == null) {
            return null;
        }
        Optional<StructureTemplateEntity> structureTemplateEntityOpt = templateRepository.findById(templateId);

        return structureTemplateEntityOpt.orElse(null);
    }

    @Override
    public StructureTemplateNodeEntity findNodeById(TemplateNodeId nodeId) {
        if (nodeId == null) {
            return null;
        }
        Optional<StructureTemplateNodeEntity> structureTemplateNodeEntityOpt = templateNodeRepository.findById(nodeId);

        return structureTemplateNodeEntityOpt.orElse(null);
    }

    @Override
    public List<StructureTemplateNodeEntity> findChildNodes(TemplateNodeId parentNodeId) {
        if (parentNodeId == null) {
            return Collections.emptyList();
        }

        return templateNodeRepository.findByParentId(parentNodeId);
    }

    @Override
    public List<StructureTemplateNodeEntity> findSubTree(TemplateNodeId rootNodeId) {
        if (rootNodeId == null) {
            return Collections.emptyList();
        }

        return templateNodeRepository.findSubTree(rootNodeId);
    }

    /**
     * 复制节点结构
     */
    private void copyNodeStructure(TemplateId sourceTemplateId, TemplateId targetTemplateId, String creator) {
        // 查询源模板的所有节点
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
                .map(StructureTemplateNodeEntity::getId).collect(Collectors.toSet());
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
    }

    /**
     * 调整节点排序
     */
    private boolean adjustNodeOrder(StructureTemplateNodeEntity node, Integer targetSortOrder) {
        // 获取同级节点列表（不包括当前节点）
        List<StructureTemplateNodeEntity> siblingNodes;
        if (node.getParentId() == null) {
            // 根节点
            siblingNodes = templateNodeRepository.findRootNodesByTemplateId(node.getTemplateId())
                    .stream()
                    .filter(n -> !n.getId().equals(node.getId()))
                    .collect(Collectors.toList());
        } else {
            // 子节点
            siblingNodes = templateNodeRepository.findByParentId(node.getParentId())
                    .stream()
                    .filter(n -> !n.getId().equals(node.getId()))
                    .collect(Collectors.toList());
        }
        // 如果没有指定排序号，放到最后
        if (targetSortOrder == null) {
            int maxSortOrder = siblingNodes.isEmpty() ? 0 :
                    siblingNodes.stream().mapToInt(StructureTemplateNodeEntity::getSortOrder).max().orElse(0);
            targetSortOrder = maxSortOrder + 1;
        }
        // 更新当前节点的排序号
        node.setSortOrder(targetSortOrder);
        templateNodeRepository.update(node);
        // 调整其他节点的排序号
        // 1. 先按排序号升序排列
        siblingNodes.sort(Comparator.comparing(StructureTemplateNodeEntity::getSortOrder));
        // 2. 重新分配排序号
        int currentOrder = 1;
        for (StructureTemplateNodeEntity sibling : siblingNodes) {
            // 如果当前分配的序号等于目标序号，跳过这个序号
            if (currentOrder == targetSortOrder) {
                currentOrder++;
            }
            // 只有当排序号需要变更时才更新
            if (sibling.getSortOrder() != currentOrder) {
                sibling.setSortOrder(currentOrder);
                templateNodeRepository.update(sibling);
            }
            currentOrder++;
        }

        return true;
    }

    /**
     * 生成节点编码
     */
    private String generateNodeCode(NodeType nodeType) {
        // 实际项目中可能需要根据业务规则生成唯一编码
        // 这里简单实现，实际应用中可能需要更复杂的逻辑
        String prefix = nodeType.name().substring(0, 3);
        String timestamp = String.valueOf(System.currentTimeMillis());

        return prefix + "_" + timestamp;
    }

    /**
     * 检查节点之间是否存在循环引用
     */
    private boolean checkCyclicReference(List<StructureTemplateNodeEntity> nodes) {
        // 构建节点ID到节点的映射
        Map<TemplateNodeId, StructureTemplateNodeEntity> nodeMap = nodes.stream()
                .collect(Collectors.toMap(StructureTemplateNodeEntity::getId, node -> node));
        // 对每个节点进行循环检测
        for (StructureTemplateNodeEntity node : nodes) {
            Set<TemplateNodeId> visited = new HashSet<>();
            if (hasCycle(node.getId(), nodeMap, visited)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 深度优先搜索检测循环引用
     */
    private boolean hasCycle(TemplateNodeId nodeId, Map<TemplateNodeId, StructureTemplateNodeEntity> nodeMap, Set<TemplateNodeId> visited) {
        if (visited.contains(nodeId)) {
            return true;
        }
        visited.add(nodeId);
        StructureTemplateNodeEntity node = nodeMap.get(nodeId);
        if (node != null && node.getParentId() != null) {
            return hasCycle(node.getParentId(), nodeMap, visited);
        }
        visited.remove(nodeId);

        return false;
    }

    /**
     * 更新子树的路径和层级
     *
     * @param oldPath  旧路径前缀
     * @param newPath  新路径前缀
     * @param oldLevel 旧层级
     * @param newLevel 新层级
     */
    private void updateSubtreePathAndLevel(String oldPath, String newPath, int oldLevel, int newLevel) {
        // 查询所有以oldPath开头的节点
        List<StructureTemplateNodeEntity> subtreeNodes = templateNodeRepository.findByPathStartingWith(oldPath + "-");
        int levelDiff = newLevel - oldLevel;
        for (StructureTemplateNodeEntity node : subtreeNodes) {
            // 替换路径前缀
            String currentPath = node.getNodePath();
            String updatedPath = newPath + currentPath.substring(oldPath.length());
            // 更新层级
            int updatedLevel = node.getNodeLevel() + levelDiff;
            // 更新节点
            node.updatePathAndLevel(updatedPath, updatedLevel);
            templateNodeRepository.update(node);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructureTemplateNodeEntity createNodeWithDraft(TemplateId templateId,
                                                           TemplateNodeId parentNodeId,
                                                           String nodeName,
                                                           String nodeNameEn,
                                                           String nodeTypeStr,
                                                           Long originId,
                                                           Integer sortOrder,
                                                           String creator,
                                                           Long sessionId,
                                                           String scopeId) {
        // 转换节点类型
        NodeType nodeType = NodeType.fromCode(nodeTypeStr);
        // 校验是否已存在某类型节点
        if (templateNodeRepository.existsCurrentTypeNode(originId, nodeType)) {
            throw new AppException("已存在相同类型的节点");
        }
        // 生成节点编码
        String nodeCode = generateNodeCode(nodeType);
        // 创建节点实体（草稿状态，不保存到数据库）
        StructureTemplateNodeEntity node;
        if (parentNodeId == null) {
            node = StructureTemplateNodeEntity.createRoot(
                    templateId, nodeType, originId, nodeCode, nodeName, nodeNameEn, sortOrder, creator);
        } else {
            node = StructureTemplateNodeEntity.createChild(
                    templateId, parentNodeId, nodeType, originId, nodeCode, nodeName, nodeNameEn, sortOrder, creator);
        }
        templateNodeRepository.save(node);
        // 创建草稿
        return draftOperationTemplate.executeCreate(
                () -> node,
                entity -> entity.getId().getId(),
                BizType.TEMPLATE_STRUCTURE_NODE,
                "创建模板结构节点"
        );
    }

    @Override
    public StructureTemplateNodeEntity updateNodeWithDraft(TemplateNodeId nodeId,
                                                           String nodeName,
                                                           String nodeNameEn,
                                                           Integer sortOrder,
                                                           Long sessionId,
                                                           String scopeId) {
        StructureTemplateNodeEntity node = findNodeById(nodeId);
        if (node == null) {
            throw new AppException("节点不存在");
        }

        return draftOperationTemplate.executeUpdate(
                node,
                entity -> entity.update(nodeName, nodeNameEn, sortOrder),
                entity -> entity.getId().getId(),
                BizType.TEMPLATE_STRUCTURE_NODE,
                "更新模板结构节点"
        );
    }

    @Override
    public boolean deleteNodeWithDraft(TemplateNodeId nodeId) {
        return updateNodeStatusWithDraft(nodeId, Status.DELETED);
    }

    @Override
    public boolean enableNodeWithDraft(TemplateNodeId nodeId) {
        return updateNodeStatusWithDraft(nodeId, Status.ENABLED);
    }

    @Override
    public boolean disableNodeWithDraft(TemplateNodeId nodeId) {
        return updateNodeStatusWithDraft(nodeId, Status.DISABLED);
    }

    /**
     * 更新节点状态（级联子节点）
     */
    private boolean updateNodeStatusWithDraft(TemplateNodeId nodeId, Status status) {
        StructureTemplateNodeEntity node = findNodeById(nodeId);
        if (node == null) {
            throw new AppException("节点不存在");
        }
        // 查询子树节点（级联）
        List<StructureTemplateNodeEntity> treeNodes = findSubTree(nodeId);
        // 为当前节点和所有子节点生成状态修改草稿
        for (StructureTemplateNodeEntity treeNode : treeNodes) {
            draftOperationTemplate.executeUpdate(
                    treeNode,
                    entity -> entity.updateStatus(status),
                    entity -> entity.getId().getId(),
                    BizType.TEMPLATE_STRUCTURE_NODE,
                    status.getInfo() + "模板结构节点（级联）"
            );
        }
        log.info("节点状态修改草稿已生成 nodeId={}, status={}, 级联节点数={}",
                nodeId.getId(), status, treeNodes.size());

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean adjustNodeSortOrderWithDraft(TemplateNodeId nodeId,
                                                Integer newSortOrder,
                                                Long sessionId,
                                                String scopeId) {
        if (newSortOrder == null || newSortOrder < 0) {
            throw new IllegalArgumentException("排序值无效");
        }
        StructureTemplateNodeEntity node = validateNode(sessionId, scopeId, nodeId);
        Integer oldSortOrder = node.getSortOrder();
        if (oldSortOrder.equals(newSortOrder)) {
            return true; // 无需调整
        }
        // 查询同级节点
        List<StructureTemplateNodeEntity> siblings;
        if (node.getParentId() == null) {
            siblings = templateNodeRepository.findRootNodesByTemplateId(node.getTemplateId());
        } else {
            siblings = templateNodeRepository.findByParentId(node.getParentId());
        }
        newSortOrder = Math.min(newSortOrder, siblings.size());
        // 生成当前节点的草稿
        Integer finalNewSortOrder = newSortOrder;
        draftOperationTemplate.executeUpdate(
                node,
                entity -> entity.updateOrder(finalNewSortOrder),
                entity -> entity.getId().getId(),
                BizType.TEMPLATE_STRUCTURE_NODE,
                "调整模板结构节点排序"
        );
        // 影响其他同级节点的排序
        for (StructureTemplateNodeEntity sibling : siblings) {
            if (sibling.getId().equals(nodeId)) {
                continue;
            }
            Integer siblingOrder = sibling.getSortOrder();
            Integer newSiblingOrder = null;
            if (oldSortOrder < newSortOrder) {
                // 向后移动：[old, new] 区间的节点前移
                if (siblingOrder > oldSortOrder && siblingOrder <= newSortOrder) {
                    newSiblingOrder = siblingOrder - 1;
                }
            } else {
                // 向前移动：[new, old] 区间的节点后移
                if (siblingOrder >= newSortOrder && siblingOrder < oldSortOrder) {
                    newSiblingOrder = siblingOrder + 1;
                }
            }
            if (newSiblingOrder != null) {
                // 为受影响的同级节点生成草稿
                final Integer finalNewSiblingOrder = newSiblingOrder;
                draftOperationTemplate.executeUpdate(
                        sibling,
                        entity -> entity.updateOrder(finalNewSiblingOrder),
                        entity -> entity.getId().getId(),
                        BizType.TEMPLATE_STRUCTURE_NODE,
                        "调整模板结构节点排序（同级影响）"
                );
            }
        }

        log.info("节点排序调整草稿已生成 nodeId={}, oldOrder={}, newOrder={}",
                nodeId.getId(), oldSortOrder, newSortOrder);
        return true;
    }

    @Override
    public int clearEditor(TemplateNodeId nodeId, String editor) {
        return templateNodeRepository.removeEditor(nodeId, editor);
    }

    @Override
    public boolean occupyAtomic(TemplateNodeId nodeId, String editor) {
        return templateNodeRepository.occupyAtomic(nodeId, editor);
    }

    @Override
    public boolean occupyAtomic(TemplateId templateId, String editor) {
        return templateRepository.occupyAtomic(templateId, editor);
    }

    @Override
    public int clearEditor(TemplateId templateId, String editor) {
        return templateRepository.removeEditor(templateId, editor);
    }

    @Override
    public StructureTemplateEntity createTemplateWithDraft(TemplateCode templateCode, String templateName, String templateDesc, String version, String creator) {
        return null;
    }

    @Override
    public StructureTemplateEntity createNewVersionWithDraft(TemplateId sourceTemplateId,
                                                             String newVersion,
                                                             String creator) {
        // 查询源模板
        Optional<StructureTemplateEntity> sourceTemplateOpt = templateRepository.findById(sourceTemplateId);
        if (sourceTemplateOpt.isEmpty()) {
            throw new AppException("源模板不存在");
        }
        StructureTemplateEntity sourceTemplate = sourceTemplateOpt.get();
        TemplateCode templateCode = sourceTemplate.getTemplateCode();
        // 检查新版本是否已存在
        if (templateRepository.existsByCodeAndVersion(templateCode, newVersion)) {
            throw new AppException(
                    String.format("模板编码[%s]和版本[%s]的组合已存在", templateCode.getCode(), newVersion));
        }
        // 创建新版本模板（使用草稿模式）
        StructureTemplateEntity newTemplate = StructureTemplateEntity.createNewVersion(
                sourceTemplateId,
                newVersion,
                templateCode,
                sourceTemplate.getTemplateName(),
                sourceTemplate.getTemplateDesc(),
                creator
        );
        // 使用草稿模式创建模板（只创建模板基础信息，不复制节点）
        draftOperationTemplate.executeCreate(
                () -> newTemplate,
                entity -> entity.getId().getId(),
                BizType.TEMPLATE_STRUCTURE,
                "创建模板新版本"
        );
        // 注意：这里只创建模板草稿，不复制节点结构
        // 节点复制需要等模板审核通过后再进行
        log.info("创建模板新版本草稿成功（仅模板信息，不含节点） sourceTemplateId={}, newVersion={}, newTemplateId={}",
                sourceTemplateId.getId(), newVersion, newTemplate.getId() != null ? newTemplate.getId().getId() : "pending");

        return newTemplate;
    }

    /**
     * 复制节点结构（草稿模式）
     */
    private void copyNodeStructureWithDraft(TemplateId sourceTemplateId, TemplateId targetTemplateId, String creator) {
        // 查询源模板的所有节点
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
            // 设置虚拟节点ID
            newRootNode.setId(new TemplateNodeId(rootNode.getId().getId() + System.currentTimeMillis()));
            // 使用草稿模式保存节点
            draftOperationTemplate.executeCreate(
                    () -> newRootNode,
                    entity -> entity.getId().getId(),
                    BizType.TEMPLATE_STRUCTURE_NODE,
                    "复制模板根节点"
            );
            oldToNewNodeMap.put(rootNode.getId(), newRootNode);
        }
        // 按层次复制子节点
        boolean hasNewNodes = true;
        Set<TemplateNodeId> processedNodeIds = rootNodes.stream()
                .map(StructureTemplateNodeEntity::getId).collect(Collectors.toSet());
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
                    // 使用草稿模式保存节点
                    draftOperationTemplate.executeCreate(
                            () -> newNode,
                            entity -> entity.getId().getId(),
                            BizType.TEMPLATE_STRUCTURE_NODE,
                            "复制模板子节点"
                    );
                    oldToNewNodeMap.put(sourceNode.getId(), newNode);
                    processedNodeIds.add(sourceNode.getId());
                    hasNewNodes = true;
                }
            }
        }
        log.info("复制节点结构草稿完成 sourceTemplateId={}, targetTemplateId={}, 节点数={}",
                sourceTemplateId.getId(), targetTemplateId.getId(), sourceNodes.size());
    }

    @Override
    public boolean updateTemplateInfoWithDraft(TemplateId templateId,
                                               String templateName,
                                               String templateDesc) {
        // 查询模板是否存在
        Optional<StructureTemplateEntity> optionalTemplate = templateRepository.findById(templateId);
        if (optionalTemplate.isEmpty()) {
            throw new AppException("模板不存在 templateId=" + templateId.getId());
        }
        StructureTemplateEntity template = optionalTemplate.get();
        // 更新模板信息
        template.setTemplateName(templateName);
        template.setTemplateDesc(templateDesc);

        // 使用草稿模式更新
        draftOperationTemplate.executeUpdate(
                template,
                entity -> {
                    entity.setTemplateName(templateName);
                    entity.setTemplateDesc(templateDesc);
                },
                entity -> entity.getId().getId(),
                BizType.TEMPLATE_STRUCTURE,
                "更新模板信息"
        );
        log.info("更新模板信息草稿成功 templateId={}", templateId.getId());

        return true;
    }

    @Override
    public boolean editTemplateStatusWithDraft(TemplateId templateId, Status status) {
        // 查询模板是否存在
        Optional<StructureTemplateEntity> optionalTemplate = templateRepository.findById(templateId);
        if (optionalTemplate.isEmpty()) {
            throw new AppException("模板不存在 templateId=" + templateId.getId());
        }
        StructureTemplateEntity template = optionalTemplate.get();
        // 使用草稿模式启用
        draftOperationTemplate.executeUpdate(
                template,
                entity -> entity.updateStatus(status),
                entity -> entity.getId().getId(),
                BizType.TEMPLATE_STRUCTURE,
                status.getInfo() + "模板"
        );
        log.info("更新模板状态草稿成功 templateId={}", templateId.getId());

        return true;
    }

    /**
     * 验证节点并合并草稿
     */
    private StructureTemplateNodeEntity validateNode(Long sessionId, String scopeId, TemplateNodeId nodeId) {
        // 先尝试从草稿中查询
        Optional<EditDraftEntity> draftOpt = editDraftService.findDraftByTargetId(
                sessionId, scopeId, nodeId.getId(), BizType.TEMPLATE_STRUCTURE_NODE);
        if (draftOpt.isPresent()) {
            EditDraftEntity draft = draftOpt.get();
            return JSON.parseObject(draft.getNewContent(),
                    new TypeReference<StructureTemplateNodeEntity>() {
                    }.getType());
        }
        // 从正式数据查询
        Optional<StructureTemplateNodeEntity> nodeOpt = templateNodeRepository.findById(nodeId);
        if (nodeOpt.isEmpty()) {
            throw new AppException("节点不存在 nodeId=" + nodeId.getId());
        }

        return nodeOpt.get();
    }

}
