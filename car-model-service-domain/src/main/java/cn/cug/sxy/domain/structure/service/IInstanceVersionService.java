package cn.cug.sxy.domain.structure.service;

import cn.cug.sxy.domain.structure.model.entity.StructureInstanceEntity;
import cn.cug.sxy.domain.structure.model.valobj.InstanceCode;
import cn.cug.sxy.domain.structure.model.valobj.InstanceId;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例版本服务接口
 * @Author Auto
 */
public interface IInstanceVersionService {

    /**
     * 创建新版本（全量复制节点，状态为DRAFT）
     * 如果已存在DRAFT版本，返回该版本
     *
     * @param sourceInstanceId 源实例ID
     * @param creator          创建人
     * @return 新版本实例实体
     */
    StructureInstanceEntity createNewVersion(InstanceId sourceInstanceId, String creator);

    /**
     * 启用版本（更新映射表，将旧版本设为DISABLED，新版本设为ENABLED）
     *
     * @param instanceId 要启用的实例ID
     */
    void activateVersion(InstanceId instanceId);

    /**
     * 根据实例编码查询启用版本
     *
     * @param instanceCode 实例编码
     * @return 启用版本的实例实体
     */
    Optional<StructureInstanceEntity> findActiveVersionByCode(InstanceCode instanceCode);

    /**
     * 查询实例的所有版本
     *
     * @param instanceCode 实例编码
     * @return 所有版本的实例列表
     */
    List<StructureInstanceEntity> findAllVersionsByCode(InstanceCode instanceCode);

    /**
     * 生成下一个版本号
     *
     * @param instanceCode 实例编码
     * @return 下一个版本号
     */
    String generateNextVersion(InstanceCode instanceCode);

    /**
     * 禁用版本
     *
     * @param instanceId 要禁用的实例ID
     */
    void disableVersion(InstanceId instanceId);

    /**
     * 删除版本
     *
     * @param instanceId 要删除的实例ID
     */
    void deleteVersion(InstanceId instanceId);

    /**
     * 检查实例版本是否是当前启用版本
     *
     * @param instanceId 实例ID
     * @return 是否是启用版本
     */
    boolean isActiveVersion(InstanceId instanceId);

}

