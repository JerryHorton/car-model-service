package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.infrastructure.dao.po.InstanceActiveVersionPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * @version 1.0
 * @Date 2025/10/22
 * @Description 实例启用版本映射数据访问接口
 * @Author Auto
 */
@Mapper
public interface IInstanceActiveVersionDao {

    /**
     * 插入映射记录
     *
     * @param po 映射PO
     * @return 影响的行数
     */
    int insert(InstanceActiveVersionPO po);

    /**
     * 更新映射记录
     *
     * @param po 映射PO
     * @return 影响的行数
     */
    int update(InstanceActiveVersionPO po);

    /**
     * 根据实例编码查询
     *
     * @param instanceCode 实例编码
     * @return 映射PO
     */
    InstanceActiveVersionPO selectByInstanceCode(@Param("instanceCode") String instanceCode);

    /**
     * 根据实例ID查询
     *
     * @param instanceId 实例ID
     * @return 映射PO
     */
    InstanceActiveVersionPO selectByInstanceId(@Param("instanceId") Long instanceId);

    /**
     * 删除映射记录
     *
     * @param instanceCode 实例编码
     * @return 影响的行数
     */
    int deleteByInstanceCode(@Param("instanceCode") String instanceCode);

}

