package cn.cug.sxy.domain.series.adapter.repository;

import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.*;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/21 15:31
 * @Description 车型系列仓储接口
 * @Author jerryhotton
 */

public interface ICarSeriesRepository {

    /**
     * 保存车型系列实体
     *
     * @param carSeriesEntity 车型系列实体
     */
    CarSeriesEntity save(CarSeriesEntity carSeriesEntity);

    /**
     * 删除车型系列
     *
     * @param seriesId 系列ID
     * @return 是否删除成功
     */
    boolean remove(SeriesId seriesId);

    /**
     * 根据系列ID查找车型系列
     *
     * @param seriesId 系列ID
     * @return 车型系列实体，如果不存在则返回空
     */
    Optional<CarSeriesEntity> findById(SeriesId seriesId);

    /**
     * 根据系列编码查找车型系列
     *
     * @param seriesCode 系列编码
     * @return 车型系列实体，如果不存在则返回空
     */
    Optional<CarSeriesEntity> findByCode(SeriesCode seriesCode);

    /**
     * 根据品牌查找车型系列列表
     *
     * @param brand 品牌
     * @return 车型系列实体列表
     */
    List<CarSeriesEntity> findSeriesByBrand(Brand brand);

    /**
     * 根据系列名称模糊查询车型系列列表
     *
     * @param seriesName 系列名称（部分匹配）
     * @return 车型系列实体列表
     */
    List<CarSeriesEntity> findBySeriesNameLike(String seriesName);

    /**
     * 查询所有车型系列
     *
     * @return 车型系列实体列表
     */
    List<CarSeriesEntity> findAll();

    /**
     * 检查系列编码是否已存在
     *
     * @param seriesCode 系列编码
     * @return 是否已存在
     */
    boolean existsByCode(SeriesCode seriesCode);

    /**
     * 更新车型系列
     *
     * @param carSeriesEntity 车型系列实体
     * @return 更新的记录数
     */
    int update(CarSeriesEntity carSeriesEntity);

    /**
     * 查询车型系列分页列表
     *
     * @param code        车型系列编码
     * @param brand       品牌名称
     * @param seriesName  车型系列名称
     * @param description 车型系列描述
     * @param pageNo      页码
     * @param pageSize    每页数量
     * @return 车型系列分页列表
     */
    CarSeriesPage queryPage(SeriesCode code, Brand brand, String seriesName, String description, Integer pageNo, Integer pageSize);

    /**
     * 原子地占用编辑锁
     *
     * @param seriesId 车系ID
     * @param editor   编辑人
     * @return 是否成功占用
     */
    boolean occupyAtomic(SeriesId seriesId, String editor);

    /**
     * 清除编辑人
     *
     * @param seriesId 车系ID
     * @param editor   编辑人
     * @return 更新的记录数
     */
    int clearEditor(Long seriesId, String editor);

}
