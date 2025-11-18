package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/7/28 19:17
 * @Description 车型结构树模板节点持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class TemplateStructureNodePO extends BasePO {

    /**
     * 节点ID
     */
    private Long id;
    /**
     * 模板ID
     */
    private Long templateId;
    /**
     * 父节点ID，根节点为null
     */
    private Long parentId;
    /**
     * 节点名称
     */
    private String nodeName;
    /**
     * 节点英文名称
     */
    private String nodeNameEn;
    /**
     * 节点类型：CATEGORY-系统大类, GROUP-系统组, PART-备件, OTHER-其他
     */
    private String nodeType;
    /**
     * 节点编码
     */
    private String nodeCode;
    /**
     * 原始ID，指向系统大类或系统分组
     */
    private Long originId;
    /**
     * 排序序号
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

}
