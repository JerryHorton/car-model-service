package cn.cug.sxy.infrastructure.dao.po;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * @version 1.0
 * @Date 2025/7/28 19:17
 * @Description 车型结构树模板持久化对象
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
public class TemplateStructurePO extends BasePO {

    /**
     * 主键ID
     */
    private Long id;
    /**
     * 模板编码
     */
    private String templateCode;
    /**
     * 模板名称
     */
    private String templateName;
    /**
     * 模板描述
     */
    private String templateDesc;
    /**
     * 版本号
     */
    private String version;
     /**
      * 源模板ID
      */
    private Long sourceTemplateId;

}
