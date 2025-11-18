package cn.cug.sxy.infrastructure.dao;

import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.SeriesCode;
import cn.cug.sxy.infrastructure.dao.po.CarSeriesPO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/7/21 15:05
 * @Description 车系数据访问层接口
 * @Author jerryhotton
 */

@Mapper
public interface ICarSeriesDao {

    /**
     * 新增车系
     *
     * @param carSeriesPO 车系PO
     */
    void insert(CarSeriesPO carSeriesPO);

    /**
     * 根据车系ID删除车系
     *
     * @param seriesId 车系ID
     */
    int deleteBySeriesId(Long seriesId);

    /**
     * 根据车系ID查询车系
     *
     * @param seriesId 车系ID
     * @return 车系PO
     */
    CarSeriesPO selectById(Long seriesId);

    /**
     * 根据车系编码查询车系
     *
     * @param seriesCode 车系编码
     * @return 车系PO
     */
    CarSeriesPO selectBySeriesCode(String seriesCode);

    /**
     * 根据品牌查询车系
     *
     * @param seriesBrand 品牌名称
     * @return 车系PO列表
     */
    List<CarSeriesPO> selectBySeriesBrand(String seriesBrand);

    /**
     * 根据车系名称模糊查询车系
     *
     * @param seriesNameLike 车系名称模糊查询字符串
     * @return 车系PO列表
     */
    List<CarSeriesPO> selectBySeriesNameLike(String seriesNameLike);

    /**
     * 查询所有车系
     *
     * @return 车系PO列表
     */
    List<CarSeriesPO> selectAll();

    /**
     * 更新车系
     *
     * @param carSeriesPO 车系PO
     * @return 更新影响行数
     */
    int update(CarSeriesPO carSeriesPO);

    /**
     * 根据条件查询车系
     *
     * @param code        车系编码
     * @param brand       品牌名称
     * @param seriesName  车系名称
     * @param description 车系描述
     * @return 车系PO列表
     */
    List<CarSeriesPO> selectByCondition(@Param("code") String code, @Param("brand") String brand, @Param("seriesName") String seriesName, @Param("description") String description);

    /**
     * 原子地占用编辑锁（不再使用，由updateCurrentEditor替代）
     *
     * @param seriesId 车系ID
     * @param editor   编辑人
     * @return 更新影响行数
     */
    @Deprecated
    int occupyAtomic(@Param("seriesId") Long seriesId, @Param("editor") String editor);

    /**
     * 移除编辑人
     *
     * @param seriesId 车系ID
     * @param editor   编辑人
     * @return 更新影响行数
     */
    int removeEditor(@Param("seriesId") Long seriesId, @Param("editor") String editor);

    /**
     * 更新当前编辑人
     *
     * @param seriesId 车系ID
     * @param editor   编辑人
     * @return 更新影响行数
     */
    int updateCurrentEditor(@Param("seriesId") Long seriesId, @Param("editor") String editor);

}
