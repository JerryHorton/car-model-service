package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.SubWorkHourTemplateInfo;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourCode;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import cn.cug.sxy.types.enums.Status;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时命令服务接口
 * @Author jerryhotton
 */

public interface IWorkHourCommandService {

    /**
     * 创建主工时
     *
     * @param workHourEntity 工时实体
     * @return 创建的工时实体
     */
    WorkHourEntity createMainWorkHour(WorkHourEntity workHourEntity);

    /**
     * 创建主工时草稿
     *
     * @param workHourEntity 工时实体
     * @param sessionId      会话ID
     * @param scopeId        作用域ID
     * @return 创建的工时实体
     */
    WorkHourEntity createMainWorkHourDraft(WorkHourEntity workHourEntity, Long sessionId, String scopeId);

    /**
     * 创建子工时
     *
     * @param subWorkHour 子工时实体
     * @return 创建的工时实体
     */
    WorkHourEntity createSubWorkHour(WorkHourEntity subWorkHour);

    /**
     * 创建子工时草稿
     *
     * @param subWorkHour 子工时实体
     * @param sessionId   会话ID
     * @param scopeId     作用域ID
     * @return 创建的工时实体
     */
    WorkHourEntity createSubWorkHourDraft(WorkHourEntity subWorkHour, Long sessionId, String scopeId);

    /**
     * 更新工时
     *
     * @param workHourId    工时ID
     * @param code          工时编码
     * @param description   工时描述
     * @param standardHours 标准工时
     * @param stepOrder     步骤顺序号
     * @param status        状态
     * @return 更新后的工时实体
     */
    WorkHourEntity updateWorkHour(
            WorkHourId workHourId,
            String code,
            String description,
            BigDecimal standardHours,
            Integer stepOrder,
            Status status);


    /**
     * 更新工时（草稿状态）
     *
     * @param workHourId    工时ID
     * @param code          工时编码
     * @param description   工时描述
     * @param standardHours 标准工时
     * @param stepOrder     步骤顺序号
     * @param status        状态
     * @param sessionId     会话ID
     * @param scopeId       作用域ID
     * @return 更新后的工时实体
     */
    WorkHourEntity updateWorkHourWithDraft(
            WorkHourId workHourId,
            String code,
            String description,
            BigDecimal standardHours,
            Integer stepOrder,
            Status status,
            Long sessionId,
            String scopeId);

    /**
     * 启用工时
     *
     * @param workHourId 工时ID
     * @return 是否成功
     */
    boolean enableWorkHour(WorkHourId workHourId);

    /**
     * 启用工时（草稿状态）
     *
     * @param workHourId 工时ID
     * @return 是否成功
     */
    boolean enableWorkHourWithDraft(WorkHourId workHourId);

    /**
     * 禁用工时
     *
     * @param workHourId 工时ID
     * @return 是否成功
     */
    boolean disableWorkHour(WorkHourId workHourId);

    /**
     * 禁用工时（草稿状态）
     *
     * @param workHourId 工时ID
     * @return 是否成功
     */
    boolean disableWorkHourWithDraft(WorkHourId workHourId);

    /**
     * 删除工时
     *
     * @param workHourId 工时ID
     * @return 是否成功
     */
    boolean deleteWorkHour(WorkHourId workHourId);

    /**
     * 删除工时（草稿状态）
     *
     * @param workHourId 工时ID
     * @return 是否成功
     */
    boolean deleteWorkHourWithDraft(WorkHourId workHourId);

    /**
     * 批量上传子工时
     *
     * @param file     Excel文件
     * @param parentId 父工时ID
     * @param creator  创建人
     * @return 批量上传结果列表
     */
    List<WorkHourBatchUploadResultEntity> batchUploadSubWorkHoursDraft(MultipartFile file, WorkHourId parentId, String creator);

    /**
     * 上传工时批量上传模板
     *
     * @param file Excel模板文件
     */
    void uploadTemplate(MultipartFile file);

    /**
     * 清除工时的编辑人
     *
     * @param bizKey 工时ID
     * @param editor 编辑人
     * @return 影响行数
     */
    int clearEditor(Long bizKey, String editor);

    /**
     * 占用工时编辑锁
     *
     * @param workHourId 工时ID
     * @param editor     编辑人
     * @return 是否成功
     */
    boolean occupyAtomic(WorkHourId workHourId, String editor);

    /**
     * 从模板信息创建完整工时树（主工时+子工时，状态为DRAFT）
     *
     * @param mainCode 主工时代码
     * @param mainDescription 主工时描述
     * @param subWorkHourInfos 子工时信息列表（领域对象）
     * @param partId 备件ID
     * @param usageId 用法ID
     * @param sessionId 会话ID
     * @param scopeId 作用域ID
     * @param creator 创建人
     * @return 创建的主工时实体（包含子工时列表）
     */
    WorkHourEntity createWorkHourTreeFromTemplateDraft(
            String mainCode,
            String mainDescription,
            List<SubWorkHourTemplateInfo> subWorkHourInfos,
            Long partId,
            Long usageId,
            Long sessionId,
            String scopeId,
            String creator);

}