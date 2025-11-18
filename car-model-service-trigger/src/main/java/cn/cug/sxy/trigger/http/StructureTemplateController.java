package cn.cug.sxy.trigger.http;

import cn.cug.sxy.api.IStructureTemplateService;
import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;
import cn.cug.sxy.domain.draft.service.context.CurrentUserContext;
import cn.cug.sxy.domain.draft.service.merge.TemplateNodeDraftMerge;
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

import java.util.*;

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
    private final TemplateNodeDraftMerge templateNodeDraftMerge;
    private final cn.cug.sxy.domain.draft.service.merge.TemplateDraftMerge templateDraftMerge;

    public StructureTemplateController(
            ITemplateService templateService,
            TemplateNodeDraftMerge templateNodeDraftMerge,
            cn.cug.sxy.domain.draft.service.merge.TemplateDraftMerge templateDraftMerge) {
        this.templateService = templateService;
        this.templateNodeDraftMerge = templateNodeDraftMerge;
        this.templateDraftMerge = templateDraftMerge;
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
            // 1.创建模版（草稿模式）
            StructureTemplateEntity template = templateService.createTemplateWithDraft(
                    new TemplateCode(templateCode),
                    templateName,
                    templateDesc,
                    version,
                    CurrentUserContext.username()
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
            // 合并草稿
            List<StructureTemplateEntity> mergedTemplateEntities =
                    templateDraftMerge.mergeList(templatePage.getTemplates());
            List<TemplateBaseVO> templateBaseVOS = mergedTemplateEntities.stream()
                    .map(ToVOConverter::convertToTemplateBaseVO)
                    .toList();
            log.info("查询车型结构树模版列表成功 templateCode={}, status={}, pageNo={}, pageSize={}, total={}",
                    templateCode, status, pageNo, pageSize, templatePage.getTotal());

            return TemplateBasePageVO.builder()
                    .pageNo(pageNo)
                    .pageSize(pageSize)
                    .total(templatePage.getTotal())
                    .totalPages(templatePage.getTotalPages())
                    .templates(templateBaseVOS)
                    .build();
        }, "查询车型结构树模版列表");
    }

    @RequestMapping(value = "edit_template_status", method = RequestMethod.POST)
    @Override
    public Response<Boolean> editTemplateStatus(@RequestBody @Valid TemplateEditStatusRequestDTO requestDTO) {
        Long templateId = requestDTO.getTemplateId();
        Status status = Status.fromCode(requestDTO.getStatus());
        log.info("编辑车型结构树模版状态（草稿） templateId={}, status={}", templateId, status);

        return ControllerHelper.executeWithFailureData(() -> {
            if (templateId == null) {
                throw new AppException(ResponseCode.ILLEGAL_PARAMETER);
            }
            // 使用草稿模式更新模板状态
            boolean updated = templateService.editTemplateStatusWithDraft(new TemplateId(templateId), status);
            log.info("更新车型结构树模版状态草稿成功 templateId={}, updated={}", templateId, updated);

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
    public Response<TemplateBaseVO> createNewVersion(@RequestBody @Valid TemplateNewVersionRequestDTO requestDTO) {
        Long templateId = requestDTO.getTemplateId();
        String newVersion = requestDTO.getNewVersion();
        String creator = requestDTO.getCreator();
        log.info("创建车型结构树模版新版本（草稿） templateId={}, newVersion={}, creator={}",
                templateId, newVersion, creator);

        return ControllerHelper.execute(() -> {
            // 使用草稿模式创建新版本
            StructureTemplateEntity newTemplate = templateService.createNewVersionWithDraft(
                    new TemplateId(templateId),
                    requestDTO.getNewVersion(),
                    requestDTO.getCreator()
            );
            TemplateBaseVO templateBaseVO = ToVOConverter.convertToTemplateBaseVO(newTemplate);
            log.info("创建车型结构树模版新版本草稿成功 templateId={} newVersion={} creator={}",
                    templateId, newVersion, creator);
            return templateBaseVO;
        }, "创建车型结构树模版新版本 templateId=" + templateId);
    }

    @RequestMapping(value = "add_node", method = RequestMethod.POST)
    @Override
    public Response<TemplateNodeVO> addNode(@RequestBody @Valid TemplateAddNodeRequestDTO requestDTO) {
        Long templateId = requestDTO.getTemplateId();
        String nodeName = requestDTO.getNodeName();
        log.info("添加车型结构树模版节点（草稿） templateId={}, nodeName={}", templateId, nodeName);

        return ControllerHelper.execute(() -> {
            // 使用草稿模式创建节点
            StructureTemplateNodeEntity createdNode = templateService.createNodeWithDraft(
                    new TemplateId(templateId),
                    requestDTO.getParentNodeId() == null ? null : new TemplateNodeId(requestDTO.getParentNodeId()),
                    requestDTO.getNodeName(),
                    requestDTO.getNodeNameEn(),
                    requestDTO.getNodeType(),
                    requestDTO.getOriginId(),
                    requestDTO.getSortOrder(),
                    CurrentUserContext.username(),
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );

            log.info("添加车型结构树模版节点草稿成功 templateId={}, nodeName={}", templateId, nodeName);
            return ToVOConverter.convertToNodeVO(createdNode);
        }, "添加车型结构树模版节点 templateId=" + templateId);
    }

    @RequestMapping(value = "move_node", method = RequestMethod.POST)
    @Override
    public Response<Boolean> moveNode(@RequestBody @Valid TemplateMoveNodeRequestDTO requestDTO) {
        Long nodeId = requestDTO.getNodeId();
        Integer sortOrder = requestDTO.getSortOrder();
        log.info("移动车型结构树模版节点（草稿） nodeId={}, sortOrder={}", nodeId, sortOrder);

        return ControllerHelper.executeWithFailureData(() -> {
            boolean success = templateService.adjustNodeSortOrderWithDraft(
                    new TemplateNodeId(nodeId),
                    sortOrder,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            log.info("移动车型结构树模版节点草稿成功 nodeId={}, sortOrder={}", nodeId, sortOrder);

            return success;
        }, "移动车型结构树模版节点 nodeId=" + nodeId, false);
    }

    @RequestMapping(value = "delete_node", method = RequestMethod.POST)
    @Override
    public Response<Integer> deleteNode(@RequestParam Long nodeId) {
        log.info("删除车型结构树模版节点（草稿） nodeId={}", nodeId);

        return ControllerHelper.execute(() -> {
            // 使用草稿模式删除节点（级联删除子节点）
            boolean success = templateService.deleteNodeWithDraft(new TemplateNodeId(nodeId));
            log.info("删除车型结构树模版节点草稿成功 nodeId={}", nodeId);
            // 返回1表示成功，0表示失败（保持与原API接口一致）
            return success ? 1 : 0;
        }, "删除车型结构树模版节点 nodeId=" + nodeId);
    }

    @RequestMapping(value = "enable_node", method = RequestMethod.POST)
    @Override
    public Response<Boolean> enableNode(@RequestParam Long nodeId) {
        log.info("启用车型结构树模版节点（草稿） nodeId={}", nodeId);

        return ControllerHelper.executeWithFailureData(() -> {
            // 使用草稿模式启用节点（级联启用子节点）
            boolean success = templateService.enableNodeWithDraft(new TemplateNodeId(nodeId));
            log.info("启用车型结构树模版节点草稿成功 nodeId={}", nodeId);
            return success;
        }, "启用车型结构树模版节点 nodeId=" + nodeId, false);
    }

    @RequestMapping(value = "disable_node", method = RequestMethod.POST)
    @Override
    public Response<Boolean> disableNode(@RequestParam Long nodeId) {
        log.info("禁用车型结构树模版节点（草稿） nodeId={}", nodeId);

        return ControllerHelper.executeWithFailureData(() -> {
            // 使用草稿模式禁用节点（级联禁用子节点）
            boolean success = templateService.disableNodeWithDraft(new TemplateNodeId(nodeId));
            log.info("禁用车型结构树模版节点草稿成功 nodeId={}", nodeId);
            return success;
        }, "禁用车型结构树模版节点 nodeId=" + nodeId, false);
    }

    /**
     * 获取模板详情VO（合并草稿）
     */
    private TemplateDetailVO getTemplateDetail(TemplateId templateId) {
        Map<String, Object> templateData = templateService.getTemplateWithFullTree(templateId);
        StructureTemplateEntity template = (StructureTemplateEntity) templateData.get("template");
        @SuppressWarnings("unchecked")
        List<StructureTemplateNodeEntity> nodes = (List<StructureTemplateNodeEntity>) templateData.get("nodes");
        // 合并模板草稿
        template = templateDraftMerge.merge(template);
        // 合并节点草稿
        nodes = templateNodeDraftMerge.mergeList(nodes);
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
            StructureTemplateNodeEntity node = templateService.createNodeWithDraft(
                    templateId,
                    parentNodeId,
                    nodeDTO.getNodeName(),
                    nodeDTO.getNodeNameEn(),
                    nodeDTO.getNodeType(),
                    nodeDTO.getOriginId(),
                    nodeDTO.getSortOrder(),
                    creator,
                    CurrentUserContext.sessionId(),
                    CurrentUserContext.scopeId()
            );
            // 递归处理子节点
            createNodeTree(templateId, node.getId(), nodeDTO.getChildren(), creator);
        }
    }

    /**
     * 构建树形结构
     */
    private List<TemplateNodeTreeVO> buildNodeTree(List<StructureTemplateNodeEntity> nodes) {
        // 先按排序序号排序
        nodes.sort(Comparator.comparing(StructureTemplateNodeEntity::getSortOrder));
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

}
