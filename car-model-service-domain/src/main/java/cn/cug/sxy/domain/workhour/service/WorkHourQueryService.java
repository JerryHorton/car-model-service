package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.draft.service.merge.WorkHourDraftMerge;
import cn.cug.sxy.domain.part.model.valobj.PartId;
import cn.cug.sxy.domain.workhour.adapter.repository.IWorkHourRepository;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourPage;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.types.enums.Status;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时查询服务实现
 * @Author jerryhotton
 */

@Service
public class WorkHourQueryService implements IWorkHourQueryService {

    private final IWorkHourRepository workHourRepository;
    private final WorkHourDraftMerge workHourDraftMerge;

    public WorkHourQueryService(
            IWorkHourRepository workHourRepository,
            WorkHourDraftMerge workHourDraftMerge) {
        this.workHourRepository = workHourRepository;
        this.workHourDraftMerge = workHourDraftMerge;
    }

    @Override
    public WorkHourEntity getById(WorkHourId workHourId) {
        Optional<WorkHourEntity> workHourEntityOpt = workHourRepository.findById(workHourId);
        return workHourEntityOpt.orElse(null);
    }

    @Override
    public WorkHourEntity getByCode(WorkHourCode workHourCode) {
        Optional<WorkHourEntity> workHourEntityOpt = workHourRepository.findByCode(workHourCode);
        return workHourEntityOpt.orElse(null);
    }

    @Override
    public List<WorkHourEntity> getByParentId(WorkHourId parentId) {
        return workHourRepository.findByParentId(parentId);
    }

    @Override
    public WorkHourPage getMainWorkHours(Long usageId, String codeKeyword, Status status, int pageNo, int pageSize) {
        return workHourRepository.findMainWorkHoursByCondition(usageId, codeKeyword, status, pageNo, pageSize);
    }

    @Override
    public List<WorkHourEntity> getByStatus(Status status) {
        return workHourRepository.findByStatus(status);
    }

    @Override
    public List<WorkHourEntity> getByType(WorkHourType type) {
        return workHourRepository.findByType(type);
    }

    @Override
    public WorkHourEntity getWorkHourTree(WorkHourId workHourId) {
        // 先查找根节点
        Optional<WorkHourEntity> rootOpt = workHourRepository.findById(workHourId);
        if (rootOpt.isEmpty()) {
            return null;
        }
        WorkHourEntity root = rootOpt.get();
        // 递归构建树结构
        buildWorkHourTree(root);

        return root;
    }

    @Override
    public List<WorkHourEntity> getWorkHourTreeByPartId(PartId partId) {
        List<WorkHourEntity> mainWorkHours = workHourRepository.findMainByPartId(partId);

        return mainWorkHours.stream()
                .map(root -> {
                    buildWorkHourTree(root);
                    return root;
                })
                .collect(Collectors.toList());
    }

    @Override
    public boolean isCodeExists(WorkHourCode workHourCode) {
        return workHourRepository.existsByCode(workHourCode);
    }

    @Override
    public byte[] getWorkHourTemplate() {
        return workHourRepository.getWorkHourTemplate();
    }

    /**
     * 递归构建工时树
     */
    private void buildWorkHourTree(WorkHourEntity parent) {
        List<WorkHourEntity> children = workHourRepository.findByParentId(parent.getId());
        workHourDraftMerge.mergeList(children);
        children.sort(Comparator.comparing(WorkHourEntity::getStepOrder));
        if (!children.isEmpty()) {
            // 为每个子节点递归构建子树
            for (WorkHourEntity child : children) {
                buildWorkHourTree(child);
            }
            // 将子节点设置到父节点的children属性中
            parent.setChildren(children);
        }
    }

}