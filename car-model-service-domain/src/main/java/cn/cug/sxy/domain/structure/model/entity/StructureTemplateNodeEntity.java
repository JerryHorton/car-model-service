package cn.cug.sxy.domain.structure.model.entity;

import cn.cug.sxy.domain.structure.model.valobj.NodeType;
import cn.cug.sxy.types.common.BaseEntity;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;
import cn.cug.sxy.domain.structure.model.valobj.TemplateNodeId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/7/28 15:45
 * @Description 车型结构树模板节点实体
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class StructureTemplateNodeEntity extends BaseEntity {

    /**
     * 节点ID
     */
    private TemplateNodeId id;
    /**
     * 所属模板ID
     */
    private TemplateId templateId;
    /**
     * 父节点ID，根节点为null
     */
    private TemplateNodeId parentId;
    /**
     * 节点类型
     */
    private NodeType nodeType;
    /**
     * 节点编码
     */
    private String nodeCode;
    /**
     * 原始ID，指向系统大类或系统分组
     */
    private Long originId;
    /**
     * 节点名称
     */
    private String nodeName;
    /**
     * 节点英文名称
     */
    private String nodeNameEn;
    /**
     * 排序顺序
     */
    private Integer sortOrder;
    /**
     * 节点层级，从0开始
     */
    private Integer nodeLevel;
    /**
     * 节点路径，格式：rootId-parentId-...
     */
    private String nodePath;

    /**
     * 创建根节点
     *
     * @param templateId 所属模板ID
     * @param nodeType   节点类型
     * @param originId   原始ID
     * @param nodeCode   节点编码
     * @param nodeName   节点名称
     * @param nodeNameEn 节点英文名称
     * @param sortOrder  排序顺序
     * @param creator    创建人
     * @return 模板节点实体
     */
    public static StructureTemplateNodeEntity createRoot(TemplateId templateId, NodeType nodeType, Long originId,
                                                         String nodeCode, String nodeName, String nodeNameEn,
                                                         Integer sortOrder, String creator) {
        return StructureTemplateNodeEntity.builder()
                .templateId(templateId)
                .parentId(null)
                .nodeType(nodeType)
                .originId(originId)
                .nodeCode(nodeCode)
                .nodeName(nodeName)
                .nodeNameEn(nodeNameEn)
                .sortOrder(sortOrder != null ? sortOrder : 0)
                .status(Status.DRAFT)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    /**
     * 创建子节点
     *
     * @param templateId 所属模板ID
     * @param parentId   父节点ID
     * @param nodeType   节点类型
     * @param originId   原始ID
     * @param nodeCode   节点编码
     * @param nodeName   节点名称
     * @param nodeNameEn 节点英文名称
     * @param sortOrder  排序顺序
     * @param creator    创建人
     * @return 模板节点实体
     */
    public static StructureTemplateNodeEntity createChild(TemplateId templateId, TemplateNodeId parentId,
                                                          NodeType nodeType, Long originId, String nodeCode, String nodeName,
                                                          String nodeNameEn, Integer sortOrder, String creator) {
        return StructureTemplateNodeEntity.builder()
                .templateId(templateId)
                .parentId(parentId)
                .nodeType(nodeType)
                .originId(originId)
                .nodeCode(nodeCode)
                .nodeName(nodeName)
                .nodeNameEn(nodeNameEn)
                .sortOrder(sortOrder != null ? sortOrder : 0)
                .status(Status.DRAFT)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    /**
     * 更新节点基本信息
     *
     * @param nodeName   节点名称
     * @param nodeNameEn 节点英文名称
     * @param sortOrder  排序顺序
     */
    public void update(String nodeName, String nodeNameEn, Integer sortOrder) {
        this.nodeName = nodeName;
        this.nodeNameEn = nodeNameEn;
        if (sortOrder != null) {
            this.sortOrder = sortOrder;
        }
    }

    /**
     * 更新节点状态
     *
     * @param status 状态
     */
    public void updateStatus(Status status) {
        this.setStatus(status);
    }

    /**
     * 更新父节点
     *
     * @param parentId 父节点ID
     */
    public void updateParent(TemplateNodeId parentId) {
        this.parentId = parentId;
    }

    /**
     * 更新节点路径和层级
     *
     * @param nodePath  节点路径
     * @param nodeLevel 节点层级
     */
    public void updatePathAndLevel(String nodePath, Integer nodeLevel) {
        this.nodePath = nodePath;
        this.nodeLevel = nodeLevel;
    }

    /**
     * 更新排序顺序
     *
     * @param sortOrder 排序顺序
     */
    public void updateOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    /**
     * 启用节点
     */
    public void enable() {
        this.setStatus(Status.ENABLED);
    }

    /**
     * 禁用节点
     */
    public void disable() {
        this.setStatus(Status.DISABLED);
    }

    /**
     * 删除节点（标记删除）
     */
    public void delete() {
        this.setStatus(Status.DELETED);
    }

}
