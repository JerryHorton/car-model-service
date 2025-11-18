package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatBatchUploadResultEntity;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.types.enums.Status;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板命令服务接口
 * @Author jerryhotton
 */

public interface IWorkHourFormatCommandService {

    /**
     * 创建工时模板
     *
     * @param workHourFormatEntity 工时模板实体
     * @return 工时模板实体（带ID）
     */
    WorkHourFormatEntity createWorkHourFormat(WorkHourFormatEntity workHourFormatEntity);

    /**
     * 创建工时模板草稿
     *
     * @param workHourFormatEntity 工时模板实体
     * @param sessionId            会话ID
     * @param scopeId           作用域ID
     * @return 工时模板实体
     */
    WorkHourFormatEntity createWorkHourFormatDraft(WorkHourFormatEntity workHourFormatEntity, Long sessionId, String scopeId);

    /**
     * 更新工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @param code             工时代码
     * @param description      工时描述
     * @param type             工时类型
     * @param status           状态
     * @return 更新后的工时模板实体
     */
    WorkHourFormatEntity updateWorkHourFormat(
            WorkHourFormatId workHourFormatId,
            String code,
            String description,
            String type,
            Status status);

    /**
     * 更新工时模板（草稿状态）
     *
     * @param workHourFormatId 工时模板ID
     * @param code             工时代码
     * @param description      工时描述
     * @param type             工时类型
     * @param status           状态
     * @param sessionId        会话ID
     * @param scopeId           作用域ID
     * @return 更新后的工时模板实体
     */
    WorkHourFormatEntity updateWorkHourFormatWithDraft(
            WorkHourFormatId workHourFormatId,
            String code,
            String description,
            String type,
            Status status,
            Long sessionId,
            String scopeId);



    /**
     * 启用工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean enableWorkHourFormat(WorkHourFormatId workHourFormatId);

    /**
     * 启用工时模板（草稿状态）
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean enableWorkHourFormatWithDraft(WorkHourFormatId workHourFormatId);

    /**
     * 禁用工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean disableWorkHourFormat(WorkHourFormatId workHourFormatId);

    /**
     * 禁用工时模板（草稿状态）
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean disableWorkHourFormatWithDraft(WorkHourFormatId workHourFormatId);

    /**
     * 删除工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean deleteWorkHourFormat(WorkHourFormatId workHourFormatId);

    /**
     * 删除工时模板（草稿状态）
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean deleteWorkHourFormatWithDraft(WorkHourFormatId workHourFormatId);

    /**
     * 批量上传工时模板（Excel）
     *
     * @param file    Excel文件
     * @param creator 创建人
     * @return 批量上传结果列表
     */
    List<WorkHourFormatBatchUploadResultEntity> batchUploadWorkHourFormatDraft(MultipartFile file, String creator);

    /**
     * 上传工时模板文件
     *
     * @param file 模板文件
     */
    void uploadTemplate(MultipartFile file);

    /**
     * 清除工时模板的编辑人
     *
     * @param bizKey 工时模板ID
     * @param editor 编辑人
     * @return 影响行数
     */
    int clearEditor(Long bizKey, String editor);

    /**
     * 占用工时模板编辑锁
     *
     * @param workHourFormatId 工时模板ID
     * @param editor           编辑人
     * @return 是否成功
     */
    boolean occupyAtomic(WorkHourFormatId workHourFormatId, String editor);

}

