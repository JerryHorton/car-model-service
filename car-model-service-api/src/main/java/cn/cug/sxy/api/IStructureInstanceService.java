package cn.cug.sxy.api;

import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/7/31 15:53
 * @Description 车型结构树实例服务接口
 * @Author jerryhotton
 */

public interface IStructureInstanceService {

    /**
     * 创建实例
     *
     * @param requestDTO 实例创建请求DTO
     * @return 实例详情VO
     */
    Response<InstanceDetailVO> createInstance(InstanceCreateRequestDTO requestDTO);

    /**
     * 获取实例详情
     *
     * @param instanceId 实例ID
     * @return 实例详情VO
     */
    Response<InstanceDetailVO> getInstanceDetail(Long instanceId);

    /**
     * 查询实例列表
     *
     * @param requestDTO 查询实例请求DTO
     * @return 实例基础分页VO
     */
    Response<InstanceBasePageVO> queryInstances(InstanceQueryRequestDTO requestDTO);

    /**
     * 创建实例新版本
     *
     * @param requestDTO 新版本请求DTO
     * @return 实例详情VO
     */
    Response<InstanceDetailVO> createNewVersion(InstanceNewVersionRequestDTO requestDTO);

    /**
     * 添加节点
     *
     * @param requestDTO 添加节点请求DTO
     * @return 实例节点VO
     */
    Response<InstanceNodeVO> addNode(InstanceAddNodeRequestDTO requestDTO);

    /**
     * 移动节点
     *
     * @param requestDTO 移动节点请求DTO
     * @return 移动结果
     */
    Response<Boolean> moveNode(InstanceMoveNodeRequestDTO requestDTO);

    /**
     * 查询实例节点的子节点
     *
     * @param parentId 父节点ID
     * @return 实例节点VO列表
     */
    Response<List<InstanceNodeVO>> queryChildNode(Long parentId);

    /**
     * 删除节点
     *
     * @param nodeId 节点ID
     * @return 删除的节点数量
     */
    Response<Integer> deleteNode(Long nodeId);

    /**
     * 校验实例结构
     *
     * @param instanceId 实例ID
     * @return 校验结果VO
     */
    Response<InstanceValidateResultVO> validateStructure(Long instanceId);

    /**
     * 发布实例
     *
     * @param requestDTO 发布实例请求DTO
     * @return 发布结果
     */
    Response<Boolean> publishInstance(InstancePublishRequestDTO requestDTO);

    /**
     * 取消发布实例
     *
     * @param instanceId 实例ID
     * @return 取消发布结果
     */
    Response<Boolean> unpublishInstance(Long instanceId);

    /**
     * 启用实例
     *
     * @param instanceId 实例ID
     * @return 启用结果
     */
    Response<Boolean> enableInstance(Long instanceId);

    /**
     * 禁用实例
     *
     * @param instanceId 实例ID
     * @return 禁用结果
     */
    Response<Boolean> disableInstance(Long instanceId);

    /**
     * 比较实例差异
     *
     * @param instanceId1 实例ID1
     * @param instanceId2 实例ID2
     * @return 实例差异VO
     */
    Response<InstanceCompareResultVO> compareInstances(Long instanceId1, Long instanceId2);

    /**
     * 创建新版本（从模板创建，自动生成版本号）
     *
     * @param instanceId 源实例ID
     * @return 新版本实例详情
     */
    Response<InstanceDetailVO> createVersionFromInstance(Long instanceId);

    /**
     * 启用版本
     *
     * @param instanceId 实例ID
     * @return 启用结果
     */
    Response<Boolean> activateVersion(Long instanceId);

    /**
     * 根据实例编码查询启用版本
     *
     * @param instanceCode 实例编码
     * @return 启用版本实例详情
     */
    Response<InstanceDetailVO> getActiveVersionByCode(String instanceCode);

    /**
     * 查询实例的所有版本
     *
     * @param instanceCode 实例编码
     * @return 所有版本的实例列表
     */
    Response<List<InstanceBaseVO>> findAllVersions(String instanceCode);

    /**
     * 禁用版本
     *
     * @param instanceId 实例ID
     * @return 禁用结果
     */
    Response<Boolean> disableVersion(Long instanceId);

    /**
     * 删除版本
     *
     * @param instanceId 实例ID
     * @return 删除结果
     */
    Response<Boolean> deleteVersion(Long instanceId);

    /**
     * 删除实例（删除实例及其所有节点）
     *
     * @param instanceId 实例ID
     * @return 删除结果
     */
    Response<Boolean> deleteInstance(Long instanceId);

    /**
     * 恢复实例（将DELETED状态恢复为ENABLED）
     *
     * @param instanceId 实例ID
     * @return 恢复结果
     */
    Response<Boolean> restoreInstance(Long instanceId);

}
