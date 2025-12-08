package cn.cug.sxy.domain.structure.adapter.repository;

import cn.cug.sxy.domain.structure.model.entity.InstanceActiveVersionEntity;
import cn.cug.sxy.domain.structure.model.valobj.InstanceCode;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;

import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例启用版本映射仓储接口
 * @Author Auto
 */
public interface IInstanceActiveVersionRepository {

    /**
     * 保存映射记录
     *
     * @param entity 映射实体
     */
    void save(InstanceActiveVersionEntity entity);

    /**
     * 更新映射记录
     *
     * @param entity 映射实体
     * @return 更新的记录数
     */
    int update(InstanceActiveVersionEntity entity);

    /**
     * 根据实例编码查询
     *
     * @param instanceCode 实例编码
     * @return 映射实体
     */
    Optional<InstanceActiveVersionEntity> findByInstanceCode(InstanceCode instanceCode);

    /**
     * 根据实例ID查询
     *
     * @param instanceId 实例ID
     * @return 映射实体
     */
    Optional<InstanceActiveVersionEntity> findByInstanceId(InstanceId instanceId);

    /**
     * 删除映射记录
     *
     * @param instanceCode 实例编码
     * @return 删除的记录数
     */
    int deleteByInstanceCode(InstanceCode instanceCode);

}

