package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IStructureTemplateService;
import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateEntity;
import cn.cug.sxy.domain.structure.model.entity.StructureTemplateNodeEntity;
import cn.cug.sxy.domain.structure.model.valobj.*;
import cn.cug.sxy.domain.structure.service.ITemplateService;
import cn.cug.sxy.trigger.http.converter.ToVOConverter;
import cn.cug.sxy.trigger.http.util.ControllerHelper;
import cn.cug.sxy.types.enums.ResponseCode;
import cn.cug.sxy.types.enums.Status;
import cn.cug.sxy.types.exception.AppException;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/7/29 11:19
 * @Description 车型结构树模版服务
 * @Author jerryhotton
 */

@Slf4j
@RestController
@CrossOrigin("*")
@RequestMapping("/api/v1/structure/template/")
public class StructureTemplateController implements IStructureTemplateService {

    private final ITemplateService templateService;
    private final cn.cug.sxy.domain.structure.service.ITemplateVersionService templateVersionService;

    public StructureTemplateController(
            ITemplateService templateService,
            cn.cug.sxy.domain.structure.service.ITemplateVersionService templateVersionService) {
        this.templateService = templateService;
        this.templateVersionService = templateVersionService;
    }

    @RequestMapping(value = "create", method = RequestMethod.POST)
    @Override
    public Response<TemplateDetailVO> createTemplate(@RequestBody @Valid TemplateCreateRequestDTO requestDTO) {
        String templateCode = requestDTO.getTemplateCode();
        String templateName = requestDTO.getTemplateName();
        String templateDesc = requestDTO.getTemplateDesc();
        String version = requestDTO.getVersion();
        String creator = requestDTO.getCreator();
        log.info("创建车型结构树模版 templateCode={}, templateName={}, templateDesc={}, version={}, creator={}",
                templateCode, templateName, templateDesc, version, creator);

        return ControllerHelper.execute(() -> {
            // 1.创建模版
            StructureTemplateEntity template = templateService.createTemplate(
                    new TemplateCode(templateCode),
                    templateName,
                    templateDesc,
                    version,
                    creator
            );
            // 2. 批量创建节点
            if (requestDTO.getNodes() != null && !requestDTO.getNodes().isEmpty()) {
                createNodeTree(template.getId(), null, requestDTO.getNodes(), creator);
            }
            // 3. 查询创建的完整树并返回
            TemplateDetailVO templateDetail = getTemplateDetail(template.getId());
            log.info("创建车型结构树模版成功 templateId={}, templateCode={}, templateName={}, templateDesc={}, version={}, creator={}",
                    template.getId().getId(), templateCode, templateName, templateDesc, version, creator);
            return templateDetail;
        }, "创建车型结构树模版 templateCode=" + templateCode);
    }

    @RequestMapping(value = "get_template_detail", method = RequestMethod.GET)
    @Override
    public Response<TemplateDetailVO> getTemplateDetail(@RequestParam Long templateId) {
        log.info("获取车型结构树模版详情 templateId={}", templateId);

        return ControllerHelper.execute(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            TemplateDetailVO templateDetail = getTemplateDetail(new TemplateId(templateId));
            log.info("获取车型结构树模版详情成功 templateId={}", templateId);

            return templateDetail;
        }, "获取车型结构树模版详情 templateId=" + templateId);
    }

    @RequestMapping(value = "query_templates", method = RequestMethod.POST)
    @Override
    public Response<TemplateBasePageVO> queryTemplates(@RequestBody TemplateQueryRequestDTO requestDTO) {
        String templateCode = requestDTO.getTemplateCode();
        String status = requestDTO.getStatus();
        String nameKeyword = requestDTO.getNameKeyword();
        Integer pageNo = requestDTO.getPageNo();
        Integer pageSize = requestDTO.getPageSize();
        log.info("查询车型结构树模版列表 templateCode={}, status={}, nameKeyword={}, pageNo={}, pageSize={}",
                templateCode, status, nameKeyword, pageNo, pageSize);

        return ControllerHelper.execute(() -> {
            StructureTemplatePageVO templatePage = templateService.findTemplates(
                    StringUtils.isBlank(templateCode) ? null : new TemplateCode(templateCode),
                    StringUtils.isBlank(status) ? null : Status.fromCode(status),
                    nameKeyword,
                    pageNo,
                    pageSize
            );
            log.info("查询车型结构树模版列表成功 templateCode={}, status={}, pageNo={}, pageSize={}, total={}",
                    templateCode, status, pageNo, pageSize, templatePage.getTotal());

            return TemplateBasePageVO.builder()
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .total(templatePage.getTotal())
                    .totalPages(templatePage.getTotalPages())
                    .templates(templatePage.getTemplates().stream()
                            .map(ToVOConverter::convertToTemplateBaseVO)
                            .collect(Collectors.toList()))
                    .build();
        }, "查询车型结构树模版列表");
    }

    @RequestMapping(value = "edit_status", method = RequestMethod.POST)
    @Override
    public Response<Boolean> editTemplateStatus(@RequestBody @Valid TemplateEditStatusRequestDTO requestDTO) {
        Long templateId = requestDTO.getTemplateId();
        Status status = Status.fromCode(requestDTO.getStatus());
        log.info("编辑车型结构树模版状态 templateId={}, status={}", templateId, status);

        return ControllerHelper.executeWithFailureData(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            // 更新模板状态
            boolean updated = status == Status.ENABLED 
                    ? templateService.enableTemplate(new TemplateId(templateId))
                    : templateService.disableTemplate(new TemplateId(templateId));
            log.info("更新车型结构树模版状态成功 templateId={}, status={}, updated={}", templateId, status, updated);

            return updated;
        }, "更新车型结构树模版状态 templateId=" + templateId, false);
    }

    @RequestMapping(value = "validate_structure", method = RequestMethod.POST)
    @Override
    public Response<TemplateValidateResultVO> validateStructure(@RequestParam Long templateId) {
        log.info("校验车型结构树模版 templateId={}", templateId);

        return ControllerHelper.execute(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            Map<String, Object> validateResult = templateService.validateTemplateStructure(new TemplateId(templateId));
            boolean valid = (boolean) validateResult.get("valid");
            @SuppressWarnings("unchecked")
            List<String> issues = (List<String>) validateResult.get("issues");
            TemplateValidateResultVO resultVO = TemplateValidateResultVO.builder()
                    .valid(valid)
                    .issues(issues)
                    .build();
            log.info("校验车型结构树模版成功 templateId={}, valid={}", templateId, valid);
            return resultVO;
        }, "校验车型结构树模版 templateId=" + templateId);
    }

    @RequestMapping(value = "create_new_version", method = RequestMethod.POST)
    @Override
    public Response<TemplateDetailVO> createNewVersion(@RequestBody @Valid TemplateNewVersionRequestDTO requestDTO) {
        Long templateId = requestDTO.getTemplateId();
        String newVersion = requestDTO.getNewVersion();
        String creator = requestDTO.getCreator();
        log.info("创建车型结构树模版新版本 templateId={}, newVersion={}, creator={}",
                templateId, newVersion, creator);

        return ControllerHelper.execute(() -> {
            // 使用版本服务创建新版本（自动复制节点）
            StructureTemplateEntity newTemplate = templateVersionService.createNewVersion(
                    new TemplateId(templateId),
                    creator
            );
            TemplateDetailVO templateDetail = getTemplateDetail(newTemplate.getId());
            log.info("创建车型结构树模版新版本成功 templateId={} newVersion={} creator={}",
                    templateId, newTemplate.getVersion(), creator);
            return templateDetail;
        }, "创建车型结构树模版新版本 templateId=" + templateId);
    }

    @RequestMapping(value = "add_node", method = RequestMethod.POST)
    @Override
    public Response<TemplateNodeVO> addNode(@RequestBody @Valid TemplateAddNodeRequestDTO requestDTO) {
        Long templateId = requestDTO.getTemplateId();
        String nodeName = requestDTO.getNodeName();
        log.info("添加车型结构树模版节点 templateId={}, nodeName={}", templateId, nodeName);

        return ControllerHelper.execute(() -> {
            // 检查是否是启用版本
            if (templateVersionService.isActiveVersion(new TemplateId(templateId))) {
                throw new AppException("不能修改当前启用版本，请先创建新版本进行编辑");
            }

            // 创建节点
            StructureTemplateNodeEntity createdNode = templateService.addNode(
                    new TemplateId(templateId),
                    requestDTO.getParentNodeId() == null ? null : new TemplateNodeId(requestDTO.getParentNodeId()),
                    requestDTO.getNodeName(),
                    requestDTO.getNodeNameEn(),
                    requestDTO.getNodeType(),
                    requestDTO.getOriginId(),
                    requestDTO.getSortOrder(),
                    CurrentUserContext.username()
            );

            log.info("添加车型结构树模版节点成功 templateId={}, nodeName={}", templateId, nodeName);
            return ToVOConverter.convertToNodeVO(createdNode);
        }, "添加车型结构树模版节点 templateId=" + templateId);
    }

    @RequestMapping(value = "move_node", method = RequestMethod.POST)
    @Override
    public Response<Boolean> moveNode(@RequestBody @Valid TemplateMoveNodeRequestDTO requestDTO) {
        Long nodeId = requestDTO.getNodeId();
        Long newParentId = requestDTO.getNewParentId();
        Integer sortOrder = requestDTO.getSortOrder();
        log.info("移动车型结构树模版节点 nodeId={}, newParentId={}, sortOrder={}", nodeId, newParentId, sortOrder);

        return ControllerHelper.executeWithFailureData(() -> {
            // 检查节点所属模板是否是启用版本
            StructureTemplateNodeEntity node = templateService.findNodeById(new TemplateNodeId(nodeId));
            if (node == null) {
                throw new AppException("节点不存在");
            }
            if (templateVersionService.isActiveVersion(node.getTemplateId())) {
                throw new AppException("不能修改当前启用版本，请先创建新版本进行编辑");
            }

            boolean success = templateService.moveNode(
                    new TemplateNodeId(nodeId),
                    newParentId == null ? null : new TemplateNodeId(newParentId),
                    sortOrder
            );
            log.info("移动车型结构树模版节点成功 nodeId={}, newParentId={}, sortOrder={}", nodeId, newParentId, sortOrder);

            return success;
        }, "移动车型结构树模版节点 nodeId=" + nodeId, false);
    }

    @RequestMapping(value = "delete_node", method = RequestMethod.POST)
    @Override
    public Response<Integer> deleteNode(@RequestParam Long nodeId) {
        log.info("删除车型结构树模版节点 nodeId={}", nodeId);

        return ControllerHelper.execute(() -> {
            // 检查节点所属模板是否是启用版本
            StructureTemplateNodeEntity node = templateService.findNodeById(new TemplateNodeId(nodeId));
            if (node == null) {
                throw new AppException("节点不存在");
            }
            if (templateVersionService.isActiveVersion(node.getTemplateId())) {
                throw new AppException("不能修改当前启用版本，请先创建新版本进行编辑");
            }

            // 删除节点（级联删除子节点）
            int deletedCount = templateService.deleteNodeAndChildren(new TemplateNodeId(nodeId));
            log.info("删除车型结构树模版节点成功 nodeId={}, deletedCount={}", nodeId, deletedCount);
            return deletedCount;
        }, "删除车型结构树模版节点 nodeId=" + nodeId);
    }

    @RequestMapping(value = "enable_node", method = RequestMethod.POST)
    @Override
    public Response<Boolean> enableNode(@RequestParam Long nodeId) {
        log.info("启用车型结构树模版节点 nodeId={}", nodeId);

        return ControllerHelper.executeWithFailureData(() -> {
            StructureTemplateNodeEntity node = templateService.findNodeById(new TemplateNodeId(nodeId));
            if (node == null) {
                throw new AppException("节点不存在");
            }
            // 检查节点所属模板是否是启用版本
            if (templateVersionService.isActiveVersion(node.getTemplateId())) {
                throw new AppException("不能修改当前启用版本，请先创建新版本进行编辑");
            }

            // 更新当前节点状态为ENABLED（直接更新到数据库）
            templateService.updateNodeStatus(new TemplateNodeId(nodeId), Status.ENABLED);
            // 级联更新所有子节点状态
            List<StructureTemplateNodeEntity> subTree = templateService.findSubTree(new TemplateNodeId(nodeId));
            for (StructureTemplateNodeEntity childNode : subTree) {
                if (!childNode.getId().equals(node.getId())) {
                    templateService.updateNodeStatus(childNode.getId(), Status.ENABLED);
                }
            }
            log.info("启用车型结构树模版节点成功 nodeId={}, 级联节点数={}", nodeId, subTree.size() - 1);
            return true;
        }, "启用车型结构树模版节点 nodeId=" + nodeId, false);
    }

    @RequestMapping(value = "disable_node", method = RequestMethod.POST)
    @Override
    public Response<Boolean> disableNode(@RequestParam Long nodeId) {
        log.info("禁用车型结构树模版节点 nodeId={}", nodeId);

        return ControllerHelper.executeWithFailureData(() -> {
            StructureTemplateNodeEntity node = templateService.findNodeById(new TemplateNodeId(nodeId));
            if (node == null) {
                throw new AppException("节点不存在");
            }
            // 检查节点所属模板是否是启用版本
            if (templateVersionService.isActiveVersion(node.getTemplateId())) {
                throw new AppException("不能修改当前启用版本，请先创建新版本进行编辑");
            }

            // 更新当前节点状态为DISABLED（直接更新到数据库）
            templateService.updateNodeStatus(new TemplateNodeId(nodeId), Status.DISABLED);
            // 级联更新所有子节点状态
            List<StructureTemplateNodeEntity> subTree = templateService.findSubTree(new TemplateNodeId(nodeId));
            for (StructureTemplateNodeEntity childNode : subTree) {
                if (!childNode.getId().equals(node.getId())) {
                    templateService.updateNodeStatus(childNode.getId(), Status.DISABLED);
                }
            }
            log.info("禁用车型结构树模版节点成功 nodeId={}, 级联节点数={}", nodeId, subTree.size() - 1);
            return true;
        }, "禁用车型结构树模版节点 nodeId=" + nodeId, false);
    }

    /**
     * 获取模板详情VO
     */
    private TemplateDetailVO getTemplateDetail(TemplateId templateId) {
        Map<String, Object> templateData = templateService.getTemplateWithFullTree(templateId);
        StructureTemplateEntity template = (StructureTemplateEntity) templateData.get("template");
        @SuppressWarnings("unchecked")
        List<StructureTemplateNodeEntity> nodes = (List<StructureTemplateNodeEntity>) templateData.get("nodes");
        // 转换为树形结构
        List<TemplateNodeTreeVO> nodeTree = buildNodeTree(nodes);

        // 构建返回VO
        return TemplateDetailVO.builder()
                .id(template.getId().getId())
                .templateCode(template.getTemplateCode().getCode())
                .templateName(template.getTemplateName())
                .templateDesc(template.getTemplateDesc())
                .version(template.getVersion())
                .status(template.getStatus().name())
                .creator(template.getCreator())
                .createdTime(template.getCreatedTime())
                .updatedTime(template.getUpdatedTime())
                .nodeTree(nodeTree)
                .build();
    }

    /**
     * 递归创建节点树
     */
    private void createNodeTree(TemplateId templateId, TemplateNodeId parentNodeId,
                                List<TemplateCreateRequestDTO.NodeCreate> nodes, String creator) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        for (TemplateCreateRequestDTO.NodeCreate nodeDTO : nodes) {
            // 创建当前节点
            StructureTemplateNodeEntity node = templateService.addNode(
                    templateId,
                    parentNodeId,
                    nodeDTO.getNodeName(),
                    nodeDTO.getNodeNameEn(),
                    nodeDTO.getNodeType(),
                    nodeDTO.getOriginId(),
                    nodeDTO.getSortOrder(),
                    creator
            );
            // 递归处理子节点
            createNodeTree(templateId, node.getId(), nodeDTO.getChildren(), creator);
        }
    }

    /**
     * 构建树形结构
     */
    private List<TemplateNodeTreeVO> buildNodeTree(List<StructureTemplateNodeEntity> nodes) {
        // 先构建节点映射
        Map<TemplateNodeId, TemplateNodeTreeVO> nodeMap = new HashMap<>();
        for (StructureTemplateNodeEntity node : nodes) {
            nodeMap.put(node.getId(), ToVOConverter.convertToNodeTreeVO(node));
        }
        // 构建树形结构
        List<TemplateNodeTreeVO> rootNodes = new ArrayList<>();
        for (StructureTemplateNodeEntity node : nodes) {
            TemplateNodeTreeVO nodeVO = nodeMap.get(node.getId());
            if (node.getParentId() == null) {
                // 根节点
                rootNodes.add(nodeVO);
            } else {
                // 子节点，添加到父节点的children列表
                TemplateNodeTreeVO parentNodeVO = nodeMap.get(node.getParentId());
                if (parentNodeVO != null) {
                    if (parentNodeVO.getChildren() == null) {
                        parentNodeVO.setChildren(new ArrayList<>());
                    }
                    parentNodeVO.getChildren().add(nodeVO);
                }
            }
        }

        return rootNodes;
    }

    @RequestMapping(value = "create_version_from_template", method = RequestMethod.POST)
    public Response<TemplateDetailVO> createVersionFromTemplate(@RequestParam Long templateId) {
        log.info("创建新版本 templateId={}", templateId);

        return ControllerHelper.execute(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            StructureTemplateEntity newTemplate = templateVersionService.createNewVersion(
                    new TemplateId(templateId),
                    CurrentUserContext.username()
            );
            TemplateDetailVO templateDetail = getTemplateDetail(newTemplate.getId());
            log.info("创建新版本成功 templateId={}, newTemplateId={}, version={}",
                    templateId, newTemplate.getId().getId(), newTemplate.getVersion());
            return templateDetail;
        }, "创建新版本 templateId=" + templateId);
    }

    @RequestMapping(value = "activate_version", method = RequestMethod.POST)
    @Override
    public Response<Boolean> activateVersion(@RequestParam Long templateId) {
        log.info("启用版本 templateId={}", templateId);

        return ControllerHelper.execute(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            templateVersionService.activateVersion(new TemplateId(templateId));
            log.info("启用版本成功 templateId={}", templateId);
            return true;
        }, "启用版本 templateId=" + templateId);
    }

    @RequestMapping(value = "get_active_version", method = RequestMethod.GET)
    @Override
    public Response<TemplateDetailVO> getActiveVersionByCode(@RequestParam String templateCode) {
        log.info("根据模板编码查询启用版本 templateCode={}", templateCode);

        return ControllerHelper.execute(() -> {
            if (StringUtils.isBlank(templateCode)) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            java.util.Optional<StructureTemplateEntity> activeVersionOpt = templateVersionService.findActiveVersionByCode(
                    new TemplateCode(templateCode));
            if (activeVersionOpt.isEmpty()) {
                throw new AppException("未找到启用版本 templateCode=" + templateCode);
            }
            TemplateDetailVO templateDetail = getTemplateDetail(activeVersionOpt.get().getId());
            log.info("根据模板编码查询启用版本成功 templateCode={}, templateId={}",
                    templateCode, activeVersionOpt.get().getId().getId());
            return templateDetail;
        }, "根据模板编码查询启用版本 templateCode=" + templateCode);
    }

    @RequestMapping(value = "find_all_versions", method = RequestMethod.GET)
    @Override
    public Response<java.util.List<TemplateBaseVO>> findAllVersions(@RequestParam String templateCode) {
        log.info("查询模板的所有版本 templateCode={}", templateCode);

        return ControllerHelper.execute(() -> {
            if (StringUtils.isBlank(templateCode)) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            java.util.List<StructureTemplateEntity> allVersions = templateVersionService.findAllVersionsByCode(
                    new TemplateCode(templateCode));
            java.util.List<TemplateBaseVO> versionVOs = allVersions.stream()
                    .map(ToVOConverter::convertToTemplateBaseVO)
                    .collect(Collectors.toList());
            log.info("查询模板的所有版本成功 templateCode={}, versionCount={}", templateCode, versionVOs.size());
            return versionVOs;
        }, "查询模板的所有版本 templateCode=" + templateCode);
    }

    @RequestMapping(value = "disable_version", method = RequestMethod.POST)
    @Override
    public Response<Boolean> disableVersion(@RequestParam Long templateId) {
        log.info("禁用版本 templateId={}", templateId);

        return ControllerHelper.execute(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            templateVersionService.disableVersion(new TemplateId(templateId));
            log.info("禁用版本成功 templateId={}", templateId);
            return true;
        }, "禁用版本 templateId=" + templateId);
    }

    @RequestMapping(value = "delete_version", method = RequestMethod.POST)
    @Override
    public Response<Boolean> deleteVersion(@RequestParam Long templateId) {
        log.info("删除版本 templateId={}", templateId);

        return ControllerHelper.execute(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            templateVersionService.deleteVersion(new TemplateId(templateId));
            log.info("删除版本成功 templateId={}", templateId);
            return true;
        }, "删除版本 templateId=" + templateId);
    }

}
