package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.structure.adapter.repository.ITemplateActiveVersionRepository;
import cn.cug.sxy.domain.structure.model.entity.TemplateActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.TemplateCode;
import cn.cug.sxy.domain.structure.model.valobj.TemplateId;
import cn.cug.sxy.infrastructure.dao.ITemplateActiveVersionDao;
import cn.cug.sxy.infrastructure.dao.converter.TemplateActiveVersionConverter;
import cn.cug.sxy.infrastructure.dao.po.TemplateActiveVersionPO;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 模板启用版本映射仓储实现
 * @Author Auto
 */
@Repository
public class TemplateActiveVersionRepository implements ITemplateActiveVersionRepository {

    private final ITemplateActiveVersionDao templateActiveVersionDao;

    public TemplateActiveVersionRepository(
            ITemplateActiveVersionDao templateActiveVersionDao) {
        this.templateActiveVersionDao = templateActiveVersionDao;
    }

    @Override
    public void save(TemplateActiveVersionEntity entity) {
        if (entity == null) {
            return;
        }
        TemplateActiveVersionPO po = TemplateActiveVersionConverter.toPO(entity);
        templateActiveVersionDao.insert(po);
        // 为插入后的实体设置ID
        if (po.getId() != null && entity.getId() == null) {
            entity.setId(po.getId());
        }
    }

    @Override
    public int update(TemplateActiveVersionEntity entity) {
        if (entity == null || entity.getTemplateCode() == null) {
            return 0;
        }
        TemplateActiveVersionPO po = TemplateActiveVersionConverter.toPO(entity);
        return templateActiveVersionDao.update(po);
    }

    @Override
    public Optional<TemplateActiveVersionEntity> findByTemplateCode(TemplateCode templateCode) {
        if (templateCode == null) {
            return Optional.empty();
        }
        TemplateActiveVersionPO po = templateActiveVersionDao.selectByTemplateCode(templateCode.getCode());
        if (po == null) {
            return Optional.empty();
        }
        return Optional.of(TemplateActiveVersionConverter.toEntity(po));
    }

    @Override
    public Optional<TemplateActiveVersionEntity> findByTemplateId(TemplateId templateId) {
        if (templateId == null) {
            return Optional.empty();
        }
        TemplateActiveVersionPO po = templateActiveVersionDao.selectByTemplateId(templateId.getId());
        if (po == null) {
            return Optional.empty();
        }
        return Optional.of(TemplateActiveVersionConverter.toEntity(po));
    }

    @Override
    public int deleteByTemplateCode(TemplateCode templateCode) {
        if (templateCode == null) {
            return 0;
        }
        return templateActiveVersionDao.deleteByTemplateCode(templateCode.getCode());
    }

}

