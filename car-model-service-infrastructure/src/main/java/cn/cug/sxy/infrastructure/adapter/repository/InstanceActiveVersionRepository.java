package cn.cug.sxy.infrastructure.adapter.repository;

import cn.cug.sxy.domain.structure.adapter.repository.IInstanceActiveVersionRepository;
import cn.cug.sxy.domain.structure.model.entity.InstanceActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.InstanceCode;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;
import cn.cug.sxy.infrastructure.dao.IInstanceActiveVersionDao;
import cn.cug.sxy.infrastructure.dao.converter.InstanceActiveVersionConverter;
import cn.cug.sxy.infrastructure.dao.po.InstanceActiveVersionPO;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例启用版本映射仓储实现
 * @Author Auto
 */
@Repository
public class InstanceActiveVersionRepository implements IInstanceActiveVersionRepository {

    private final IInstanceActiveVersionDao instanceActiveVersionDao;

    public InstanceActiveVersionRepository(
            IInstanceActiveVersionDao instanceActiveVersionDao) {
        this.instanceActiveVersionDao = instanceActiveVersionDao;
    }

    @Override
    public void save(InstanceActiveVersionEntity entity) {
        if (entity == null) {
            return;
        }
        InstanceActiveVersionPO po = InstanceActiveVersionConverter.toPO(entity);
        instanceActiveVersionDao.insert(po);
        // 为插入后的实体设置ID
        if (po.getId() != null && entity.getId() == null) {
            entity.setId(po.getId());
        }
    }

    @Override
    public int update(InstanceActiveVersionEntity entity) {
        if (entity == null || entity.getInstanceCode() == null) {
            return 0;
        }
        InstanceActiveVersionPO po = InstanceActiveVersionConverter.toPO(entity);
        return instanceActiveVersionDao.update(po);
    }

    @Override
    public Optional<InstanceActiveVersionEntity> findByInstanceCode(InstanceCode instanceCode) {
        if (instanceCode == null) {
            return Optional.empty();
        }
        InstanceActiveVersionPO po = instanceActiveVersionDao.selectByInstanceCode(instanceCode.getCode());
        if (po == null) {
            return Optional.empty();
        }
        return Optional.of(InstanceActiveVersionConverter.toEntity(po));
    }

    @Override
    public Optional<InstanceActiveVersionEntity> findByInstanceId(InstanceId instanceId) {
        if (instanceId == null) {
            return Optional.empty();
        }
        InstanceActiveVersionPO po = instanceActiveVersionDao.selectByInstanceId(instanceId.getId());
        if (po == null) {
            return Optional.empty();
        }
        return Optional.of(InstanceActiveVersionConverter.toEntity(po));
    }

    @Override
    public int deleteByInstanceCode(InstanceCode instanceCode) {
        if (instanceCode == null) {
            return 0;
        }
        return instanceActiveVersionDao.deleteByInstanceCode(instanceCode.getCode());
    }

}

