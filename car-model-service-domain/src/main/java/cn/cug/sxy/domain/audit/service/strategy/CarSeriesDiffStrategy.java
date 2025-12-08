package cn.cug.sxy.domain.audit.service.strategy;

import cn.cug.sxy.domain.audit.model.valobj.CarSeriesDiffDetail;
import cn.cug.sxy.domain.audit.model.valobj.DiffDetail;
import cn.cug.sxy.domain.audit.service.IAuditDiffStrategy;
import cn.cug.sxy.domain.draft.adapter.repository.IEditDraftRepository;
import cn.cug.sxy.domain.audit.model.entity.CreateAuditReportDetailCommand;
import cn.cug.sxy.domain.draft.model.entity.EditDraftEntity;
import cn.cug.sxy.domain.series.adapter.repository.ICarSeriesRepository;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import cn.cug.sxy.types.enums.BizType;
import cn.cug.sxy.types.enums.EditType;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/11/19
 * @Description 车系差异对比策略
 * @Author Auto
 */
@Slf4j
@Component("car_series")
public class CarSeriesDiffStrategy implements IAuditDiffStrategy {

    private final IEditDraftRepository editDraftRepository;
    private final ICarSeriesRepository carSeriesRepository;

    public CarSeriesDiffStrategy(
            IEditDraftRepository editDraftRepository,
            ICarSeriesRepository carSeriesRepository) {
        this.editDraftRepository = editDraftRepository;
        this.carSeriesRepository = carSeriesRepository;
    }

    @Override
    public boolean supports(String auditType) {
        return "car_series".equals(auditType);
    }

    @Override
    public List<? extends DiffDetail> generateDiff(CreateAuditReportDetailCommand command) {
        List<Long> detailIds = command.getAuditDetailIds();
        if (CollectionUtils.isEmpty(detailIds)) {
            return new ArrayList<>();
        }

        // auditDetails 中的 ID 是草稿ID
        return generateCarSeriesDiff(detailIds);
    }

    @Override
    public String generateTitle() {
        return "更改明细—车系";
    }

    /**
     * 生成车系差异详情
     * draftIds 是草稿ID列表
     */
    private List<CarSeriesDiffDetail> generateCarSeriesDiff(List<Long> draftIds) {
        List<CarSeriesDiffDetail> diffDetails = new ArrayList<>();
        // 批量查询草稿（只查询可用状态的）
        List<EditDraftEntity> drafts = editDraftRepository.findByIds(draftIds);
        if (CollectionUtils.isEmpty(drafts)) {
            return diffDetails;
        }
        // 过滤出车系相关的草稿
        List<EditDraftEntity> carSeriesDrafts = drafts.stream()
                .filter(draft -> BizType.CAR_SERIES.name().equals(draft.getBizType()))
                .toList();
        for (EditDraftEntity draft : carSeriesDrafts) {
            try {
                // 解析草稿内容
                CarSeriesEntity draftEntity = JSON.parseObject(
                        draft.getNewContent(),
                        new TypeReference<CarSeriesEntity>() {
                        }.getType()
                );
                // 查询正式数据
                Optional<CarSeriesEntity> officialOpt = Optional.empty();
                if (draft.getTargetId() != null) {
                    officialOpt = carSeriesRepository.findById(new SeriesId(draft.getTargetId()));
                }
                String opType = draft.getOpType();
                if (EditType.CREATE.name().equals(opType)) {
                    // 新增：草稿中有，正式表中没有
                    // 创建时间：草稿的创建时间（因为是新增的，还没有正式数据）
                    // 修改时间：null（因为是新增，不是修改）
                    if (officialOpt.isEmpty()) {
                        diffDetails.add(convertToCarSeriesDiffDetail(
                                draftEntity, "新增", draft.getOperator(), null, draft.getCreatedTime(), null));
                    }
                } else if (EditType.DELETE.name().equals(opType)) {
                    // 取消：正式表中有，草稿标记为删除
                    // 创建时间：正式数据的创建时间
                    // 修改时间：null（因为是删除，不是修改）
                    if (officialOpt.isPresent()) {
                        CarSeriesEntity official = officialOpt.get();
                        diffDetails.add(convertToCarSeriesDiffDetail(
                                official, "取消", official.getCreator(), draft.getOperator(), official.getCreatedTime(), draft.getCreatedTime()));
                    }
                } else if (EditType.UPDATE.name().equals(opType)) {
                    // 修改：两者都有，但内容不同
                    // 创建时间：正式数据的创建时间
                    // 修改时间：草稿的创建时间
                    if (officialOpt.isPresent()) {
                        CarSeriesEntity official = officialOpt.get();
                        diffDetails.add(convertToCarSeriesDiffDetail(
                                draftEntity, "修改", official.getCreator(), draft.getOperator(), official.getCreatedTime(), draft.getCreatedTime()));
                    }
                }
            } catch (Exception e) {
                log.error("生成车系差异详情失败，draftId={}", draft.getId(), e);
            }
        }

        return diffDetails;
    }

    /**
     * 转换为车系差异详情
     *
     * @param draftEntity    草稿实体（用于获取最新内容）
     * @param changeType     变更类型（新增/取消/修改）
     * @param creator        创建者（正式数据的创建者，或草稿的操作者）
     * @param modifier       修改者（草稿的操作者）
     * @param createdTime    创建时间（正式数据的创建时间，或草稿的创建时间）
     * @param modifiedTime   修改时间（草稿的创建时间，仅用于修改操作）
     */
    private CarSeriesDiffDetail convertToCarSeriesDiffDetail(
            CarSeriesEntity draftEntity,
            String changeType,
            String creator,
            String modifier,
            LocalDateTime createdTime,
            LocalDateTime modifiedTime) {

        return CarSeriesDiffDetail.builder()
                .changeType(changeType)
                .id(draftEntity.getId() != null ? draftEntity.getId().getId() : null)
                .seriesCode(draftEntity.getSeriesCode() != null ? draftEntity.getSeriesCode().getCode() : null)
                .brand(draftEntity.getBrand() != null ? draftEntity.getBrand().getName() : null)
                .seriesName(draftEntity.getSeriesName())
                .description(draftEntity.getDescription())
                .creator(creator)
                .createdTime(createdTime)
                .modifier(modifier)
                .modifiedTime(modifiedTime)
                .build();
    }

}

