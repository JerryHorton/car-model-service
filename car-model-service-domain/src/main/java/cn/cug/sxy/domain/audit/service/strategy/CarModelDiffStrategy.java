package cn.cug.sxy.domain.audit.service.strategy;

import cn.cug.sxy.domain.audit.model.valobj.CarModelDiffDetail;
import cn.cug.sxy.domain.audit.model.valobj.DiffDetail;
import cn.cug.sxy.domain.audit.service.IAuditDiffStrategy;
import cn.cug.sxy.domain.draft.adapter.repository.IEditDraftRepository;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.series.adapter.repository.ICarModelRepository;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.ModelId;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 车型差异对比策略
 * @Author Auto
 */
@Slf4j
@Component("car_model")
public class CarModelDiffStrategy implements IAuditDiffStrategy {

    private final IEditDraftRepository editDraftRepository;
    private final ICarModelRepository carModelRepository;

    public CarModelDiffStrategy(
            IEditDraftRepository editDraftRepository,
            ICarModelRepository carModelRepository) {
        this.editDraftRepository = editDraftRepository;
        this.carModelRepository = carModelRepository;
    }

    @Override
    public boolean supports(String auditType) {
        return "car_model".equals(auditType);
    }


    @Override
    public List<? extends DiffDetail> generateDiff(CreateAuditReportDetailCommand command) {
        List<Long> detailIds = command.getAuditDetailIds();
        if (CollectionUtils.isEmpty(detailIds)) {
            return new ArrayList<>();
        }
        // auditDetails 中的 ID 是草稿ID
        return generateCarModelDiff(detailIds);
    }

    @Override
    public String generateTitle() {
        return "更改明细—车型";
    }

    /**
     * 生成车型差异详情
     * draftIds 是草稿ID列表
     */
    private List<CarModelDiffDetail> generateCarModelDiff(List<Long> draftIds) {
        List<CarModelDiffDetail> diffDetails = new ArrayList<>();
        // 批量查询草稿（只查询可用状态的）
        List<EditDraftEntity> drafts = editDraftRepository.findByIds(draftIds);
        if (CollectionUtils.isEmpty(drafts)) {
            return diffDetails;
        }
        // 过滤出车型相关的草稿
        List<EditDraftEntity> carModelDrafts = drafts.stream()
                .filter(draft -> BizType.CAR_MODEL.name().equals(draft.getBizType()))
                .toList();
        for (EditDraftEntity draft : carModelDrafts) {
            try {
                // 解析草稿内容
                CarModelEntity draftEntity = JSON.parseObject(
                        draft.getNewContent(),
                        new TypeReference<CarModelEntity>() {
                        }.getType()
                );
                // 查询正式数据
                Optional<CarModelEntity> officialOpt = Optional.empty();
                if (draft.getTargetId() != null) {
                    officialOpt = carModelRepository.findById(new ModelId(draft.getTargetId()));
                }
                String opType = draft.getOpType();
                if (EditType.CREATE.name().equals(opType)) {
                    // 新增：草稿中有，正式表中没有
                    // 创建时间：草稿的创建时间（因为是新增的，还没有正式数据）
                    // 修改时间：null（因为是新增，不是修改）
                    if (officialOpt.isEmpty()) {
                        diffDetails.add(convertToCarModelDiffDetail(
                                draftEntity, "新增", draft.getOperator(), null, draft.getCreatedTime(), null));
                    }
                } else if (EditType.DELETE.name().equals(opType)) {
                    // 取消：正式表中有，草稿标记为删除
                    // 创建时间：正式数据的创建时间
                    // 修改时间：null（因为是删除，不是修改）
                    if (officialOpt.isPresent()) {
                        CarModelEntity official = officialOpt.get();
                        diffDetails.add(convertToCarModelDiffDetail(
                                draftEntity, "取消", official.getCreator(), draft.getOperator(), official.getCreatedTime(), draft.getCreatedTime()));
                    }
                } else if (EditType.UPDATE.name().equals(opType)) {
                    // 修改：两者都有，但内容不同
                    // 创建时间：正式数据的创建时间
                    // 修改时间：草稿的创建时间
                    if (officialOpt.isPresent()) {
                        CarModelEntity official = officialOpt.get();
                        diffDetails.add(convertToCarModelDiffDetail(
                                draftEntity, "修改", official.getCreator(), draft.getOperator(), draft.getCreatedTime(), draft.getCreatedTime()));
                    }
                }
            } catch (Exception e) {
                log.error("生成车型差异详情失败，draftId={}", draft.getId(), e);
            }
        }

        return diffDetails;
    }

    /**
     * 转换为车型差异详情
     *
     * @param draftEntity  草稿实体（用于获取最新内容）
     * @param changeType   变更类型（新增/取消/修改）
     * @param creator      创建人（草稿的创建人，仅用于新增操作）
     * @param modifier     修改人（草稿的操作者，仅用于取消和修改操作）
     * @param createdTime  创建时间（草稿的创建时间，仅用于新增操作）
     * @param modifiedTime 修改时间（草稿的修改时间，仅用于修改操作）
     */
    private CarModelDiffDetail convertToCarModelDiffDetail(
            CarModelEntity draftEntity,
            String changeType,
            String creator,
            String modifier,
            LocalDateTime createdTime,
            LocalDateTime modifiedTime) {

        return CarModelDiffDetail.builder()
                .changeType(changeType)
                .id(draftEntity.getId() != null ? draftEntity.getId().getId() : null)
                .modelCode(draftEntity.getModelCode() != null ? draftEntity.getModelCode().getCode() : null)
                .brand(draftEntity.getBrand() != null ? draftEntity.getBrand().getName() : null)
                .powerType(draftEntity.getPowerType() != null ? draftEntity.getPowerType().getCode() : null)
                .modelName(draftEntity.getModelName())
                .seriesId(draftEntity.getSeriesId() != null ? draftEntity.getSeriesId().getId() : null)
                .description(draftEntity.getDescription())
                .status(draftEntity.getStatus() != null ? draftEntity.getStatus().getCode() : null)
                .iconPath(draftEntity.getIconPath())
                .creator(creator)
                .createdTime(createdTime)
                .modifier(modifier)
                .modifiedTime(modifiedTime)
                .build();
    }

}

