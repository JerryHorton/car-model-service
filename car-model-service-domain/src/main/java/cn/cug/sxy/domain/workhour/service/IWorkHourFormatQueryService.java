package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatPage;
import cn.cug.sxy.types.enums.Status;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板查询服务接口
 * @Author jerryhotton
 */

public interface IWorkHourFormatQueryService {

    /**
     * 根据ID查询工时模板
     *
     * @param workHourFormatId 工时模板ID
     * @return 工时模板实体
     */
    WorkHourFormatEntity queryById(WorkHourFormatId workHourFormatId);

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
     * 获取工时模板批量上传模板文件
     *
     * @return 模板文件字节数组
     */
    byte[] getWorkHourFormatTemplate();

}

