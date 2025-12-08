package cn.cug.sxy.domain.structure.service;

import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateCode;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 模板版本服务接口
 * @Author Auto
 */
public interface ITemplateVersionService {

    /**
     * 创建新版本（全量复制节点，状态为DRAFT）
     * 如果已存在DRAFT版本，返回该版本
     *
     * @param sourceTemplateId 源模板ID
     * @param creator          创建人
     * @return 新版本模板实体
     */
    StructureTemplateEntity createNewVersion(TemplateId sourceTemplateId, String creator);

    /**
     * 启用版本（更新映射表，将旧版本设为DISABLED，新版本设为ENABLED）
     *
     * @param templateId 要启用的模板ID
     */
    void activateVersion(TemplateId templateId);

    /**
     * 根据模板编码查询启用版本
     *
     * @param templateCode 模板编码
     * @return 启用版本的模板实体
     */
    Optional<StructureTemplateEntity> findActiveVersionByCode(TemplateCode templateCode);

    /**
     * 查询模板的所有版本
     *
     * @param templateCode 模板编码
     * @return 所有版本的模板列表
     */
    List<StructureTemplateEntity> findAllVersionsByCode(TemplateCode templateCode);

    /**
     * 生成下一个版本号
     *
     * @param templateCode 模板编码
     * @return 下一个版本号
     */
    String generateNextVersion(TemplateCode templateCode);

    /**
     * 禁用版本
     *
     * @param templateId 要禁用的模板ID
     */
    void disableVersion(TemplateId templateId);

    /**
     * 删除版本
     *
     * @param templateId 要删除的模板ID
     */
    void deleteVersion(TemplateId templateId);

    /**
     * 检查模板版本是否是当前启用版本
     *
     * @param templateId 模板ID
     * @return 是否是启用版本
     */
    boolean isActiveVersion(TemplateId templateId);

}

