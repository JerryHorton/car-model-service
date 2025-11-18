package cn.cug.sxy.domain.structure.model.entity;

import cn.cug.sxy.types.common.BaseEntity;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.domain.structure.model.valobj.TemplateCode;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;

/**
 * @version 1.0
 * @Date 2025/7/28 15:43
 * @Description 车型结构树模板实体
 * @Author jerryhotton
 */

@EqualsAndHashCode(callSuper = true)
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class StructureTemplateEntity extends BaseEntity {

    /**
     * 模板ID
     */
    private TemplateId id;
    /**
     * 模板编码
     */
    private TemplateCode templateCode;
    /**
     * 模板名称
     */
    private String templateName;
    /**
     * 模板描述
     */
    private String templateDesc;
    /**
     * 模板版本
     */
    private String version;
    /**
     * 源模板ID
     */
    private TemplateId sourceTemplateId;

    /**
     * 创建车型结构树模板
     *
     * @param templateCode 模板编码
     * @param templateName 模板名称
     * @param version      模板版本
     * @param creator      创建人
     * @return 车型结构树模板实体
     */
    public static StructureTemplateEntity create(TemplateCode templateCode, String templateName, String templateDesc, String version, String creator) {
        return StructureTemplateEntity.builder()
                .templateCode(templateCode)
                .templateName(templateName)
                .templateDesc(templateDesc)
                .version(version)
                .sourceTemplateId(null)
                .status(Status.ENABLED)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    /**
     * 创建新的版本模板
     *
     * @param sourceTemplateId 源模板ID
     * @param newVersion       新的版本号
     * @param creator          创建人
     * @return 新的版本模板实体
     */
    public static StructureTemplateEntity createNewVersion(TemplateId sourceTemplateId, String newVersion, TemplateCode templateCode, String templateName, String templateDesc, String creator) {
        return StructureTemplateEntity.builder()
                .templateCode(templateCode)
                .templateName(templateName)
                .templateDesc(templateDesc)
                .version(newVersion)
                .sourceTemplateId(sourceTemplateId)
                .status(Status.ENABLED)
                .creator(creator)
                .createdTime(LocalDateTime.now())
                .updatedTime(LocalDateTime.now())
                .build();
    }

    /**
     * 更新模板基本信息
     *
     * @param templateName 模板名称
     * @param version      模板版本
     */
    public void update(String templateName, String version) {
        this.templateName = templateName;
        this.version = version;
    }

    /**
     * 更新模板状态
     *
     * @param status 状态
     */
    public void updateStatus(Status status) {
        this.setStatus(status);
    }

    /**
     * 启用模板
     */
    public void enable() {
        this.setStatus(Status.ENABLED);
    }

    /**
     * 禁用模板
     */
    public void disable() {
        this.setStatus(Status.DISABLED);
    }

    /**
     * 删除模板
     */
    public void delete() {
        this.setStatus(Status.DELETED);
    }

}
