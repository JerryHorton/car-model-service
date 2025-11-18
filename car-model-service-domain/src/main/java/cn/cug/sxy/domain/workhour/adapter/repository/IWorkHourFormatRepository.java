package cn.cug.sxy.domain.workhour.adapter.repository;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatExcelData;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatPage;
import cn.cug.sxy.types.enums.Status;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板仓储接口
 * @Author jerryhotton
 */

public interface IWorkHourFormatRepository {

    /**
     * 保存工时模板
     *
     * @param workHourFormatEntity 工时模板实体
     * @return 工时模板实体（带ID）
     */
    WorkHourFormatEntity save(WorkHourFormatEntity workHourFormatEntity);

    /**
     * 更新工时模板
     *
     * @param workHourFormatEntity 工时模板实体
     * @return 是否成功
     */
    boolean update(WorkHourFormatEntity workHourFormatEntity);

    /**
     * 根据ID查询工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 工时模板实体
     */
    Optional<WorkHourFormatEntity> findById(WorkHourFormatId workHourFormatId);

    /**
     * 根据代码查询工时模板
     *
     * @param code 工时代码
     * @return 工时模板实体
     */
    WorkHourFormatEntity findByCode(String code);

    /**
     * 检查工时代码是否存在
     *
     * @param code 工时代码
     * @return 是否存在
     */
    boolean existsByCode(String code);

    /**
     * 分页查询工时模板
     *
     * @param description 描述关键词
     * @param codeKeyword 代码关键词
     * @param type        工时类型
     * @param status      状态
     * @param pageNo      页码
     * @param pageSize    每页大小
     * @return 工时模板分页对象
     */
    WorkHourFormatPage queryPage(String description, String codeKeyword, String type, Status status, Integer pageNo, Integer pageSize);

    /**
     * 根据条件查询工时模板列表
     *
     * @param description 描述关键词
     * @param codeKeyword 代码关键词
     * @param type        工时类型
     * @param status      状态
     * @return 工时模板列表
     */
    List<WorkHourFormatEntity> queryList(String description, String codeKeyword, String type, Status status);

    /**
     * 删除工时模板（逻辑删除）
     *
     * @param workHourFormatId 工时模板ID
     * @return 是否成功
     */
    boolean deleteById(WorkHourFormatId workHourFormatId);

    /**
     * 上传工时模板文件
     *
     * @param file 模板文件
     */
    void uploadTemplate(MultipartFile file);

    /**
     * 读取工时模板Excel文件
     *
     * @param file Excel文件
     * @return 工时模板数据列表
     */
    List<WorkHourFormatExcelData> readWorkHourFormatExcel(MultipartFile file) throws IOException;

    /**
     * 获取工时模板文件
     *
     * @return 模板数据
     */
    byte[] getWorkHourFormatTemplate();

    /**
     * 校验工时模板Excel数据
     *
     * @param excelData 工时模板Excel数据
     * @return 错误信息，无错误返回null
     */
    String validateWorkHourFormatExcelData(WorkHourFormatExcelData excelData);

    /**
     * 原子性占用编辑锁
     *
     * @param workHourFormatId 工时模板ID
     * @param editor           编辑人
     * @return 是否成功
     */
    boolean occupyAtomic(WorkHourFormatId workHourFormatId, String editor);

    /**
     * 移除编辑人
     *
     * @param workHourFormatId 工时模板ID
     * @param editor           编辑人
     * @return 影响行数
     */
    int removeEditor(WorkHourFormatId workHourFormatId, String editor);

}

