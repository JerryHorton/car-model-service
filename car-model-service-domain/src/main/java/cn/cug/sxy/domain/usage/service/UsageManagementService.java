package cn.cug.sxy.domain.usage.service;

import cn.cug.sxy.domain.structure.adapter.repository.IInstanceNodeRepository;
import cn.cug.sxy.domain.structure.model.entity.StructureInstanceNodeEntity;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;
import cn.cug.sxy.domain.structure.model.valobj.InstanceNodeId;
import cn.cug.sxy.domain.structure.model.valobj.NodeType;
import cn.cug.sxy.domain.usage.adapter.repository.IUsageConfigCombinationRepository;
import cn.cug.sxy.domain.usage.adapter.repository.IUsageRepository;
import cn.cug.sxy.domain.usage.model.aggregate.UsageAggregate;
import cn.cug.sxy.domain.usage.model.entity.*;
import cn.cug.sxy.domain.usage.model.valobj.*;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * @version 1.0
 * @Date 2025/8/6 14:35
 * @Description 用法管理服务
 * @Author jerryhotton
 */

@Service
public class UsageManagementService implements IUsageManagementService {

    private final IUsageRepository usageRepository;
    private final IUsageConfigCombinationRepository combinationRepository;
    private final IInstanceNodeRepository instanceNodeRepository;
    private final IConfigQueryService configQueryService;
    private final IConfigManagementService configManagementService;

    public UsageManagementService(IUsageRepository usageRepository,
                                  IUsageConfigCombinationRepository combinationRepository,
                                  IInstanceNodeRepository instanceNodeRepository,
                                  IConfigQueryService configQueryService,
                                  IConfigManagementService configManagementService) {
        this.usageRepository = usageRepository;
        this.combinationRepository = combinationRepository;
        this.instanceNodeRepository = instanceNodeRepository;
        this.configQueryService = configQueryService;
        this.configManagementService = configManagementService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UsageCreationAggregate createUsage(Long instanceId, Long parentGroupNodeId,
                                              String usageName, MultipartFile explodedViewFile, String bizId,
                                              Integer sortOrder, String creator, List<UsageConfigCombinationSpec> combinationSpecs) {
        // 1. 验证配置组合的有效性
        if (combinationSpecs != null && !combinationSpecs.isEmpty()) {
            validateUsageCombinations(combinationSpecs);
        }
        // 2. 验证父节点存在且为GROUP类型
        InstanceNodeId parentNodeId = new InstanceNodeId(parentGroupNodeId);
        Optional<StructureInstanceNodeEntity> parentNodeOpt = instanceNodeRepository.findById(parentNodeId);
        if (parentNodeOpt.isEmpty()) {
            throw new AppException("父节点不存在");
        }
        StructureInstanceNodeEntity parentNode = parentNodeOpt.get();
        if (parentNode.getNodeType() != NodeType.GROUP) {
            throw new AppException("父节点必须是GROUP类型");
        }
        // 3. 创建用法实体
        UsageEntity usage = UsageEntity.create(bizId, usageName, creator);
        UsageEntity savedUsage = usageRepository.save(usage, explodedViewFile);
        // 4. 创建配置组合
        List<UsageConfigCombinationEntity> savedCombinations = new ArrayList<>();
        if (combinationSpecs != null && !combinationSpecs.isEmpty()) {
            savedCombinations = createCombinations(savedUsage.getId(), combinationSpecs);
        }
        // 5. 创建用法类型的实例节点
        StructureInstanceNodeEntity usageNode = createUsageInstanceNode(
                new InstanceId(instanceId), parentNodeId, savedUsage, sortOrder, creator, parentNode);
        // 6. 返回结果
        return new UsageCreationAggregate(savedUsage, savedCombinations, usageNode);
    }

    @Override
    public UsageAggregate updateUsage(UsageId usageId, String usageName,
                                      MultipartFile explodedViewFile,
                                      List<UsageConfigCombinationSpec> combinationSpecs) {
        // 查询现有用法
        Optional<UsageEntity> usageOpt = usageRepository.findById(usageId);
        if (usageOpt.isEmpty()) {
            throw new AppException("用法不存在，ID: " + usageId.getId());
        }
        // 更新用法基本信息（Repository层处理文件上传）
        UsageEntity usage = usageOpt.get();
        // 先不设置图片URL，让Repository处理
        usage.update(usageName, null);
        UsageEntity updatedUsage = usageRepository.update(usage, explodedViewFile);
        // 更新配置组合（如果提供了新的配置组合）
        List<UsageConfigCombinationEntity> updatedCombinations;
        if (combinationSpecs != null) {
            // 验证新的配置组合（含内部去重和类别冲突）
            validateUsageCombinations(combinationSpecs);
            // 与现存组合进行签名对比，支持“原地更新”：名称/排序变化直接更新，新增则创建，缺失则删除
            List<UsageConfigCombinationEntity> existing = combinationRepository.findByUsageId(usageId);
            Map<String, UsageConfigCombinationEntity> existingSigToEntity = new HashMap<>();
            if (existing != null && !existing.isEmpty()) {
                for (UsageConfigCombinationEntity e : existing) {
                    String sig = (e.getConfigItemIds() == null || e.getConfigItemIds().isEmpty())
                            ? "[]"
                            : e.getConfigItemIds().stream()
                            .map(ConfigItemId::getId)
                            .distinct()
                            .sorted()
                            .map(String::valueOf)
                            .collect(Collectors.joining(","));
                    existingSigToEntity.putIfAbsent(sig, e);
                }
            }
            List<UsageConfigCombinationEntity> resultList = new ArrayList<>();
            // 遍历期望的组合：
            // - 若携带 combinationId：优先按ID原地更新（名称/排序/配置项集合）。
            // - 若未携带ID：按签名匹配原地更新（仅名称/排序），否则创建。
            for (int i = 0; i < combinationSpecs.size(); i++) {
                UsageConfigCombinationSpec spec = combinationSpecs.get(i);
                String newSig = (spec.getConfigItemIds() == null || spec.getConfigItemIds().isEmpty())
                        ? "[]"
                        : spec.getConfigItemIds().stream()
                        .map(ConfigItemId::getId)
                        .distinct()
                        .sorted()
                        .map(String::valueOf)
                        .collect(Collectors.joining(","));
                // 1) 优先按ID更新
                if (spec.getCombinationId() != null) {
                    Optional<UsageConfigCombinationEntity> byId = combinationRepository.findById(new UsageConfigCombinationId(spec.getCombinationId()));
                    if (byId.isEmpty()) {
                        throw new AppException("要更新的配置组合不存在：ID=" + spec.getCombinationId());
                    }
                    UsageConfigCombinationEntity entity = byId.get();
                    // 若配置项集合变化，需重新计算签名并判断是否与其他现存重复
                    String oldSig = (entity.getConfigItemIds() == null || entity.getConfigItemIds().isEmpty())
                            ? "[]"
                            : entity.getConfigItemIds().stream().map(ConfigItemId::getId).distinct().sorted().map(String::valueOf).collect(Collectors.joining(","));
                    boolean itemsChanged = !Objects.equals(oldSig, newSig);
                    if (itemsChanged) {
                        UsageConfigCombinationEntity dup = existingSigToEntity.get(newSig);
                        if (dup != null && !Objects.equals(dup.getId(), entity.getId())) {
                            String dupName = dup.getCombinationName();
                            Long dupId = dup.getId() != null ? dup.getId().getId() : null;
                            throw new AppException("配置组合重复：第" + (i + 1) + "项更新后与已存在的组合(" + (dupName != null ? dupName : ("ID=" + dupId)) + ")配置项集合相同");
                        }
                    }
                    // 更新配置项组合
                    entity.updateInfo(spec.getCombinationName());
                    entity.updateConfigItems(spec.getConfigItemIds());
                    entity = combinationRepository.update(entity);
                    resultList.add(entity);
                    // 同步映射表
                    existingSigToEntity.put(newSig, entity);

                    continue;
                }
                // 2) 无ID则按签名匹配原地更新（仅名称/排序），否则创建
                UsageConfigCombinationEntity exist = existingSigToEntity.get(newSig);
                if (exist != null) {
                    boolean noNameChange = Objects.equals(spec.getCombinationName(), exist.getCombinationName());
                    if (noNameChange) {
                        throw new AppException("重复添加的配置组合：第" + (i + 1) + "项与已存在组合完全相同（名称/配置项集合均一致）");
                    }
                    exist.updateInfo(spec.getCombinationName());
                    UsageConfigCombinationEntity saved = combinationRepository.save(exist);
                    resultList.add(saved);
                } else {
                    UsageConfigCombinationEntity created = combinationRepository.save(
                            UsageConfigCombinationEntity.create(
                                    usageId,
                                    spec.getCombinationName(),
                                    spec.getConfigItemIds()
                            )
                    );
                    resultList.add(created);
                    existingSigToEntity.put(newSig, created);
                }
            }
            updatedCombinations = resultList;
        } else {
            // 不更新配置组合，查询现有的
            updatedCombinations = combinationRepository.findByUsageId(usageId);
        }

        return new UsageAggregate(updatedUsage, updatedCombinations);
    }

    @Override
    public List<UsageEntity> findUsagesByGroup(Long groupNodeId) {
        return findUsagesByGroup(groupNodeId, Status.ENABLED);
    }

    @Override
    public List<UsageEntity> findAllUsagesByGroup(Long groupNodeId) {
        return findUsagesByGroup(groupNodeId, null);
    }

    @Override
    public UsageDetailEntity findUsageDetail(UsageId usageId) {
        if (usageId == null) {
            throw new IllegalArgumentException("用法ID不能为空");
        }
        UsageDetailEntity usageDetail = new UsageDetailEntity();
        // 1. 查询用法基本信息
        Optional<UsageEntity> usageOpt = usageRepository.findById(usageId);
        if (usageOpt.isEmpty()) {
            throw new AppException("用法不存在，ID: " + usageId.getId());
        }
        usageDetail.setUsage(usageOpt.get());
        // 2. 查询配置组合
        List<UsageConfigCombinationEntity> combinations = combinationRepository.findByUsageId(usageId);
        // 3. 为每个配置组合加载完整的配置项信息
        for (UsageConfigCombinationEntity combination : combinations) {
            // 获取配置项ID列表
            List<ConfigItemId> configItemIds = combination.getConfigItemIds();
            if (configItemIds != null && !configItemIds.isEmpty()) {
                // 通过配置管理服务获取完整的配置项信息
                List<ConfigItemEntity> configItems = configQueryService.findConfigItemsByIds(configItemIds);
                combination.loadConfigItemDetails(configItems);
            }
        }
        // 4. 设置配置组合到详情实体
        usageDetail.setConfigCombinations(combinations);

        return usageDetail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteUsage(UsageId usageId) {
        if (usageId == null) {
            return false;
        }
        updateStatus(usageId, Status.DELETED);

        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restoreUsage(UsageId usageId) {
        if (usageId == null) {
            return false;
        }
        updateStatus(usageId, Status.ENABLED);

        return true;
    }

    @Override
    public void validateUsageCombinations(List<UsageConfigCombinationSpec> combinationSpecs) {
        if (combinationSpecs == null || combinationSpecs.isEmpty()) {
            // 允许没有配置组合
            return;
        }
        // 使用签名集合检测重复（配置项ID集合无序等价），保留首次出现位置
        Map<String, Integer> signatureFirstIndex = new HashMap<>();
        for (int idx = 0; idx < combinationSpecs.size(); idx++) {
            UsageConfigCombinationSpec spec = combinationSpecs.get(idx);
            // 使用规格说明的验证方法
            if (!spec.isValid()) {
                throw new AppException("配置组合规格说明无效：第" + (idx + 1) + "项");
            }
            // 验证配置项的有效性
            configManagementService.validateConfigItems(spec.getConfigItemIds());
            // 检查同类别冲突
            if (configManagementService.hasConflictingCategories(spec.getConfigItemIds())) {
                throw new AppException("配置组合中存在同类别的多个配置项：第" + (idx + 1) + "项");
            }
            // 生成配置项集合签名（去重 + 排序），用于判重
            String signature = (spec.getConfigItemIds() == null || spec.getConfigItemIds().isEmpty())
                    ? "[]"
                    : spec.getConfigItemIds().stream()
                    .map(ConfigItemId::getId)
                    .distinct()
                    .sorted()
                    .map(String::valueOf)
                    .collect(Collectors.joining(","));
            Integer first = signatureFirstIndex.get(signature);
            if (first != null) {
                throw new AppException("存在重复的配置组合：第" + (idx + 1) + "项与第" + (first + 1) + "项配置项集合相同");
            }
            signatureFirstIndex.put(signature, idx);
        }
    }

    @Override
    public boolean deleteCombination(Long combinationId) {
        return combinationRepository.deleteById(new UsageConfigCombinationId(combinationId));
    }

    private List<UsageEntity> findUsagesByGroup(Long groupNodeId, Status status) {
        if (groupNodeId == null) {
            throw new IllegalArgumentException("组节点ID不能为空");
        }
        // 1. 验证组节点存在且为GROUP类型
        InstanceNodeId nodeId = new InstanceNodeId(groupNodeId);
        Optional<StructureInstanceNodeEntity> groupNodeOpt = instanceNodeRepository.findById(nodeId);
        if (groupNodeOpt.isEmpty()) {
            throw new AppException("组节点不存在，ID: " + groupNodeId);
        }
        StructureInstanceNodeEntity groupNode = groupNodeOpt.get();
        if (groupNode.getNodeType() != NodeType.GROUP) {
            throw new AppException("节点不是GROUP类型，ID: " + groupNodeId + ", 类型: " + groupNode.getNodeType());
        }
        // 2. 查询该组下的所有用法类型子节点
        List<StructureInstanceNodeEntity> usageNodes = instanceNodeRepository.findByParentId(nodeId);
        if (usageNodes.isEmpty()) {
            return Collections.emptyList();
        }
        // 3. 提取用法ID列表
        Stream<StructureInstanceNodeEntity> stream = usageNodes.stream();
        if (status != null) {
            stream = stream.filter(node -> node.getStatus() == status);
        }
        List<UsageId> usageIds = stream
                .filter(node -> node.getUsageId() != null)
                .map(node -> new UsageId(node.getUsageId()))
                .collect(Collectors.toList());
        if (usageIds.isEmpty()) {
            return Collections.emptyList();
        }
        // 4. 批量查询用法实体
        return usageRepository.findByIds(usageIds);
    }

    private void updateStatus(UsageId usageId, Status status) {
        // 查询用法实体
        Optional<UsageEntity> usageOpt = usageRepository.findById(usageId);
        if (usageOpt.isEmpty()) {
            throw new AppException("用法不存在，ID: " + usageId.getId());
        }
        UsageEntity usage = usageOpt.get();
        // 检查状态
        if (usage.getStatus() == status) {
            return;
        }
        usage.setStatus(status);
        // 更新用法实体
        usageRepository.updateStatus(usage);
        // 更新实例节点状态
        instanceNodeRepository.updateStatusByUsageId(usageId, status);
    }

    /**
     * 创建配置组合
     *
     * @param usageId          用法ID
     * @param combinationSpecs 配置组合规格说明列表
     * @return 创建的配置组合实体列表
     */
    private List<UsageConfigCombinationEntity> createCombinations(UsageId usageId,
                                                                  List<UsageConfigCombinationSpec> combinationSpecs) {
        List<UsageConfigCombinationEntity> savedCombinations = new ArrayList<>();
        for (UsageConfigCombinationSpec spec : combinationSpecs) {
            // 创建配置组合实体
            UsageConfigCombinationEntity combination = UsageConfigCombinationEntity.create(
                    usageId,
                    spec.getCombinationName(),
                    spec.getConfigItemIds()
            );
            // 保存配置组合
            UsageConfigCombinationEntity saved = combinationRepository.save(combination);
            savedCombinations.add(saved);
        }

        return savedCombinations;
    }

    /**
     * 创建用法类型的实例节点
     */
    private StructureInstanceNodeEntity createUsageInstanceNode(
            InstanceId instanceId, InstanceNodeId parentNodeId, UsageEntity usage,
            Integer sortOrder, String creator, StructureInstanceNodeEntity parentNode) {
        // 生成节点编码
        String nodeCode = generateUsageNodeCode(usage.getId().getId());
        // 创建用法类型节点
        StructureInstanceNodeEntity usageNode = StructureInstanceNodeEntity.createChild(
                instanceId, parentNodeId, NodeType.USAGE, nodeCode, usage.getUsageName(),
                null, sortOrder, creator);
        // 设置用法ID关联
        usageNode.setUsageId(usage.getId().getId());
        // 保存节点
        instanceNodeRepository.save(usageNode);
        // 设置节点路径和层级
        if (usageNode.getId() != null) {
            String parentPath = parentNode.getNodePath();
            String nodePath = parentPath + "-" + usageNode.getId().getId();
            int nodeLevel = parentNode.getNodeLevel() + 1;
            usageNode.updatePathAndLevel(nodePath, nodeLevel);
            instanceNodeRepository.update(usageNode);
        }

        return usageNode;
    }

    /**
     * 生成用法节点编码
     */
    private String generateUsageNodeCode(Long usageId) {
        return String.format("USAGE_%d_%d", usageId, System.currentTimeMillis());
    }

}
