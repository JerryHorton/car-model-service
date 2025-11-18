package cn.cug.sxy.domain.workhour.adapter.repository;

import cn.cug.sxy.domain.part.model.valobj.PartId;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourEntity;
import cn.cug.sxy.domain.workhour.model.valobj.*;
import cn.cug.sxy.types.enums.Status;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/1/27 10:00
 * @Description 工时仓储接口
 * @Author jerryhotton
 */

public interface IWorkHourRepository {

    /**
     * 保存工时
     *
     * @param workHourEntity 工时实体
     * @return 保存后的工时实体
     */
    WorkHourEntity save(WorkHourEntity workHourEntity);

    /**
     * 保存工时（不更新父工时的标准工时）
     * 用于批量创建子工时场景，避免重复累加主工时标准工时
     *
     * @param workHourEntity 工时实体
     * @return 保存后的工时实体
     */
    WorkHourEntity saveWithoutUpdatingParent(WorkHourEntity workHourEntity);

    /**
     * 根据ID查找工时
     *
     * @param workHourId 工时ID
     * @return 工时实体
     */
    Optional<WorkHourEntity> findById(WorkHourId workHourId);

    /**
     * 根据编码查找工时
     *
     * @param workHourCode 工时代码
     * @return 工时实体
     */
    Optional<WorkHourEntity> findByCode(WorkHourCode workHourCode);

    /**
     * 根据父ID查找子工时列表
     *
     * @param parentId 父工时ID
     * @return 子工时列表
     */
    List<WorkHourEntity> findByParentId(WorkHourId parentId);

    /**
     * 查找所有主工时
     *
     * @return 主工时列表
     */
    List<WorkHourEntity> findAllMainWorkHours();

    /**
     * 根据状态查找工时列表
     *
     * @param status 状态
     * @return 工时列表
     */
    List<WorkHourEntity> findByStatus(Status status);

    /**
     * 根据类型查找工时列表
     *
     * @param type 类型
     * @return 工时列表
     */
    List<WorkHourEntity> findByType(WorkHourType type);

    /**
     * 检查编码是否存在
     *
     * @param workHourCode 工时代码
     * @return 是否存在
     */
    boolean existsByCode(WorkHourCode workHourCode);

    /**
     * 删除工时
     *
     * @param workHourId 工时ID
     * @return 是否删除成功
     */
    boolean remove(WorkHourId workHourId);

    /**
     * 更新工时
     *
     * @param workHourEntity 工时实体
     * @return 更新影响行数
     */
    int update(WorkHourEntity workHourEntity);

    /**
     * 上传工时模板
     *
     * @param file 模板文件
     */
    void uploadTemplate(MultipartFile file);

    /**
     * 读取工时Excel文件
     *
     * @param file Excel文件
     * @return 工时数据列表
     */
    List<WorkHourExcelData> readWorkHourExcel(MultipartFile file) throws IOException;

    /**
     * 获取工时模板
     *
     * @return 模板数据
     */
    byte[] getWorkHourTemplate();

    /**
     * 校验工时Excel数据
     *
     * @param excelData 工时Excel数据
     */
    String validateWorkHourExcelData(WorkHourExcelData excelData);

    /**
     * 清除工时的编辑人
     *
     * @param workHourId 工时ID
     * @param editor     编辑人
     * @return 影响行数
     */
    int removeEditor(WorkHourId workHourId, String editor);

    /**
     * 根据部件ID查找主工时列表
     *
     * @param partId 部件ID
     * @return 主工时列表
     */
    List<WorkHourEntity> findMainByPartId(PartId partId);

    /**
     * 更新工时当前编辑人
     *
     * @param workHourEntity 工时实体
     * @param editor     编辑人
     * @return 更新影响的行数
     */
    int updateCurrentEditor(WorkHourEntity workHourEntity, String editor);

    /**
     * 占用工时原子锁
     *
     * @param workHourId 工时ID
     * @param editor     编辑人
     * @return 是否占用成功
     */
    boolean occupyAtomic(WorkHourId workHourId, String editor);


    /**
     * 根据条件查询主工时分页列表
     *
     * @param usageId     用法 ID
     * @param codeKeyword 工时代码关键词
     * @param status      状态
     * @param pageNo      页码
     * @param pageSize    每页数量
     * @return 主工时分页列表
     */
    WorkHourPage findMainWorkHoursByCondition(Long usageId, String codeKeyword, Status status, int pageNo, int pageSize);

     /**
     * 根据子工时ID查找主工时ID
     *
     * @param workHourId 子工时ID
     * @return 主工时ID
     */
    WorkHourId findMainId(WorkHourId workHourId);

}