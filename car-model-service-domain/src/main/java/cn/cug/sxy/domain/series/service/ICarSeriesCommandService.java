package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.SeriesCode;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;

/**
 * @version 1.0
 * @Date 2025/7/21 15:27
 * @Description 车型系列命令服务接口
 * @Author jerryhotton
 */

public interface ICarSeriesCommandService {

    /**
     * 创建车型系列
     *
     * @param seriesCode  系列编码
     * @param brand       品牌
     * @param seriesName  系列名称
     * @param description 系列描述
     * @return 创建的车型系列实体
     * @throws IllegalArgumentException 如果系列编码已存在
     */
    CarSeriesEntity createCarSeries(
            SeriesCode seriesCode,
            Brand brand,
            String seriesName,
            String description);

    /**
     * 创建车型系列草稿
     *
     * @param seriesCode  系列编码
     * @param brand       品牌
     * @param seriesName  系列名称
     * @param description 系列描述
     * @param sessionId   会话ID
     * @param scopeId     作用域ID
     * @return 创建的车型系列实体
     * @throws IllegalArgumentException 如果系列编码已存在
     */
    CarSeriesEntity createCarSeriesDraft(
            SeriesCode seriesCode,
            Brand brand,
            String seriesName,
            String description,
            Long sessionId,
            String scopeId);

    /**
     * 删除车型系列
     *
     * @param seriesId 系列ID
     * @return 是否删除成功
     */
    boolean removeCarSeries(SeriesId seriesId);

    /**
     * 删除车型系列（草稿状态）
     *
     * @param seriesId 系列ID
     * @return 是否删除成功
     */
    boolean deleteCarSeries(SeriesId seriesId);

    /**
     * 更新车型系列
     *
     * @param carSeriesEntity 车型系列实体
     * @return 更新数量
     */
    int updateCarSeries(CarSeriesEntity carSeriesEntity);

    /**
     * 更新车型系列（草稿状态）
     *
     * @param seriesId        车系ID
     * @param seriesCode      系列编码
     * @param brand           品牌
     * @param seriesName      系列名称
     * @param description     系列描述
     * @param sessionId       会话ID
     * @param scopeId         作用域ID
     * @return 更新后的车型系列实体
     */
    CarSeriesEntity updateCarSeriesWithDraft(
            SeriesId seriesId,
            SeriesCode seriesCode,
            Brand brand,
            String seriesName,
            String description,
            Long sessionId,
            String scopeId);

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
