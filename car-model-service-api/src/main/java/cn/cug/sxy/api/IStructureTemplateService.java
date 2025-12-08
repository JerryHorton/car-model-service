package cn.cug.sxy.api;

import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.TemplateNodeVO;
import cn.cug.sxy.api.vo.TemplateBasePageVO;
import cn.cug.sxy.api.vo.TemplateDetailVO;
import cn.cug.sxy.api.vo.TemplateValidateResultVO;
import cn.cug.sxy.api.vo.TemplateBaseVO;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/7/29 10:50
 * @Description 结构树模板服务接口
 * @Author jerryhotton
 */

public interface IStructureTemplateService {

    /**
     * 创建结构树模板
     *
     * @param requestDTO 创建结构树模板请求参数
     * @return 结构树模板详情
     */
    Response<TemplateDetailVO> createTemplate(TemplateCreateRequestDTO requestDTO);

    /**
     * 获取模板详情
     *
     * @param templateId 模版ID
     * @return 结构树模板详情
     */
    Response<TemplateDetailVO> getTemplateDetail(Long templateId);

    /**
     * 查询模板列表
     *
     * @param requestDTO 模版查询请求DTO
     * @return 模板列表
     */
    Response<TemplateBasePageVO> queryTemplates(TemplateQueryRequestDTO requestDTO);

    /**
     * 删除结构树模板
     *
     * @param requestDTO 编辑状态请求DTO
     * @return 是否编辑成功
     */
    Response<Boolean> editTemplateStatus(TemplateEditStatusRequestDTO requestDTO);

    /**
     * 校验结构树模板
     *
     * @param templateId 模板ID
     * @return 校验结果
     */
    Response<TemplateValidateResultVO> validateStructure(Long templateId);

    /**
     * 创建模板新版本（全量复制节点，状态为DRAFT）
     *
     * @param requestDTO 新版本请求DTO
     * @return 新版本模板详情
     */
    Response<TemplateDetailVO> createNewVersion(TemplateNewVersionRequestDTO requestDTO);

    /**
     * 添加节点
     *
     * @param requestDTO 添加节点请求DTO
     * @return 节点VO
     */
    Response<TemplateNodeVO> addNode(TemplateAddNodeRequestDTO requestDTO);

    /**
     * 移动节点
     *
     * @param requestDTO 移动节点请求DTO
     * @return 移动结果
     */
    Response<Boolean> moveNode(TemplateMoveNodeRequestDTO requestDTO);

    /**
     * 启用节点（级联启用所有子节点）
     *
     * @param nodeId 节点ID
     * @return 启用结果
     */
    Response<Boolean> enableNode(Long nodeId);

    /**
     * 禁用节点（级联禁用所有子节点）
     *
     * @param nodeId 节点ID
     * @return 禁用结果
     */
    Response<Boolean> disableNode(Long nodeId);

    /**
     * 删除节点
     *
     * @param nodeId 节点ID
     * @return 删除的节点数量
     */
    Response<Integer> deleteNode(Long nodeId);

    /**
     * 创建新版本（全量复制节点，状态为DRAFT）
     *
     * @param templateId 源模板ID
     * @return 新版本模板详情
     */
    Response<TemplateDetailVO> createVersionFromTemplate(Long templateId);

    /**
     * 启用版本
     *
     * @param templateId 要启用的模板ID
     * @return 启用结果
     */
    Response<Boolean> activateVersion(Long templateId);

    /**
     * 根据模板编码查询启用版本
     *
     * @param templateCode 模板编码
     * @return 启用版本的模板详情
     */
    Response<TemplateDetailVO> getActiveVersionByCode(String templateCode);

    /**
     * 查询模板的所有版本
     *
     * @param templateCode 模板编码
     * @return 所有版本的模板列表
     */
    Response<List<TemplateBaseVO>> findAllVersions(String templateCode);

    /**
     * 禁用版本
     *
     * @param templateId 要禁用的模板ID
     * @return 禁用结果
     */
    Response<Boolean> disableVersion(Long templateId);

    /**
     * 删除版本
     *
     * @param templateId 要删除的模板ID
     * @return 删除结果
     */
    Response<Boolean> deleteVersion(Long templateId);

}
