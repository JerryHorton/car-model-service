package cn.cug.sxy.domain.structure.adapter.repository;

import cn.cug.sxy.domain.structure.model.entity.TemplateActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateCode;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 模板启用版本映射仓储接口
 * @Author Auto
 */
public interface ITemplateActiveVersionRepository {

    /**
     * 保存映射记录
     *
     * @param entity 映射实体
     */
    void save(TemplateActiveVersionEntity entity);

    /**
     * 更新映射记录
     *
     * @param entity 映射实体
     * @return 更新的记录数
     */
    int update(TemplateActiveVersionEntity entity);

    /**
     * 根据模板编码查询
     *
     * @param templateCode 模板编码
     * @return 映射实体
     */
    Optional<TemplateActiveVersionEntity> findByTemplateCode(TemplateCode templateCode);

    /**
     * 根据模板ID查询
     *
     * @param templateId 模板ID
     * @return 映射实体
     */
    Optional<TemplateActiveVersionEntity> findByTemplateId(TemplateId templateId);

    /**
     * 删除映射记录
     *
     * @param templateCode 模板编码
     * @return 删除的记录数
     */
    int deleteByTemplateCode(TemplateCode templateCode);

}

