package cn.cug.sxy.domain.system.adapter.repository;

import cn.cug.sxy.domain.system.model.entity.SystemGroupEntity;
import cn.cug.sxy.domain.system.model.valobj.CategoryId;
import cn.cug.sxy.domain.system.model.valobj.GroupCode;
import cn.cug.sxy.domain.system.model.valobj.GroupId;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/28 08:53
 * @Description 系统分组仓储接口
 * @Author jerryhotton
 */

public interface ISystemGroupRepository {

    /**
     * 保存系统分组
     *
     * @param systemGroupEntity 系统分组实体
     */
    void save(SystemGroupEntity systemGroupEntity);

    /**
     * 更新系统分组
     *
     * @param systemGroupEntity 系统分组实体
     * @return 更新的记录数
     */
    int update(SystemGroupEntity systemGroupEntity);

    /**
     * 根据分组编码查询系统分组
     *
     * @param groupCode 分组编码
     * @return 系统分组实体，如果不存在则返回空
     */
    Optional<SystemGroupEntity> findByGroupCode(GroupCode groupCode);

    /**
     * 根据系统大类编码查询系统分组列表
     *
     * @param categoryId 系统大类编码
     * @return 系统分组实体列表
     */
    List<SystemGroupEntity> findByCategoryId(CategoryId categoryId);

    /**
     * 查询所有系统分组
     *
     * @return 系统分组实体列表
     */
    List<SystemGroupEntity> findAll();

    /**
     * 根据状态查询系统分组
     *
     * @param status 状态编码
     * @return 系统分组实体列表
     */
    List<SystemGroupEntity> findByStatus(String status);

    /**
     * 根据名称模糊查询系统分组
     *
     * @param groupName 分组名称（部分匹配）
     * @return 系统分组实体列表
     */
    List<SystemGroupEntity> findByGroupNameLike(String groupName);

    /**
     * 检查分组编码是否已存在
     *
     * @param groupCode 分组编码
     * @return 是否已存在
     */
    boolean existsByGroupCode(GroupCode groupCode);

    /**
     * 根据ID物理删除系统分组
     *
     * @param groupId 分组ID
     * @return 删除的记录数
     */
    int deleteById(GroupId groupId);

    /**
     * 根据ID逻辑删除系统分组（更新状态为DELETED）
     *
     * @param groupId 分组ID
     * @return 更新的记录数
     */
    int logicalDeleteById(GroupId groupId);

    /**
     * 根据大类ID物理删除系统分组
     *
     * @param categoryId 大类ID
     * @return 删除的记录数
     */
    int deleteByCategoryId(CategoryId categoryId);

    /**
     * 根据大类ID逻辑删除系统分组（更新状态为DELETED）
     *
     * @param categoryId 大类ID
     * @return 更新的记录数
     */
    int logicalDeleteByCategoryId(CategoryId categoryId);

    /**
     * 原子地占用系统分组编辑锁
     *
     * @param groupId 分组ID
     * @param editor  编辑人
     * @return 是否成功占用
     */
    boolean occupyAtomic(GroupId groupId, String editor);

    /**
     * 清除系统分组编辑人
     *
     * @param groupId 分组ID
     * @param editor  编辑人
     * @return 更新的记录数
     */
    int clearEditor(Long groupId, String editor);

}
