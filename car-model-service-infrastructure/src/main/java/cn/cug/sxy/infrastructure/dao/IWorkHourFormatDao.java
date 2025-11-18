package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.infrastructure.dao.po.WorkHourFormatPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 09:27
 * @Description 工时模版数据访问接口
 * @Author jerryhotton
 */

@Mapper
public interface IWorkHourFormatDao {

    /**
     * 插入工时模版
     *
     * @param workHourFormatPO 工时模版持久化对象
     * @return 影响行数
     */
    int insert(WorkHourFormatPO workHourFormatPO);

    /**
     * 更新工时模版
     *
     * @param workHourFormatPO 工时模版持久化对象
     * @return 影响行数
     */
    int update(WorkHourFormatPO workHourFormatPO);

    /**
     * 删除工时模版
     *
     * @param id 工时模版ID
     * @return 影响行数
     */
    int deleteById(Long id);

    /**
     * 检查工时模版编码是否存在
     *
     * @param workHourFormatCode 工时模版编码
     * @return 存在的记录数
     */
    boolean existsByCode(String workHourFormatCode);

    /**
     * 根据工时模版ID和编辑人查询工时模版
     *
     * @param id     工时模版ID
     * @param editor 编辑人
     * @return 工时模版持久化对象
     */
    WorkHourFormatPO selectByIdAndEditor(@Param("id") Long id, @Param("editor") Long editor);

    /**
     * 根据条件查询工时模版
     *
     * @param status      状态
     * @param code        编码
     * @return 工时模版列表
     */
    List<WorkHourFormatPO> selectByCondition(@Param("description") String description, @Param("status") String status, @Param("code") String code, @Param("type") String type);

    /**
     * 移除编辑人
     *
     * @param id     工时模版ID
     * @param editor 编辑人
     * @return 影响行数
     */
    int removeEditor(@Param("id") Long id, @Param("editor") String editor);

    /**
     * 更新当前编辑人
     *
     * @param id     工时模版ID
     * @param editor 编辑人
     * @return 影响行数
     */
    int updateCurrentEditor(@Param("id") Long id, @Param("editor") String editor);

}
