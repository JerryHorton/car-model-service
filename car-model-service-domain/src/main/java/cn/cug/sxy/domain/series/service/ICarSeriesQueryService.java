package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.CarSeriesPage;
import cn.cug.sxy.domain.series.model.valobj.SeriesCode;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/21 15:23
 * @Description 车型系列查询服务接口
 * @Author jerryhotton
 */

public interface ICarSeriesQueryService {

    /**
     * 根据系列ID查询车型系列
     *
     * @param seriesId 系列ID
     * @return 车型系列实体，如果不存在则返回空
     */
    CarSeriesEntity getById(SeriesId seriesId);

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
     * 查询所有车型系列
     *
     * @return 所有车型系列实体列表
     */
    List<CarSeriesEntity> getAll();

    /**
     * 检查系列编码是否已存在
     *
     * @param seriesCode 系列编码
     * @return 是否已存在
     */
    boolean isCodeExists(SeriesCode seriesCode);

}
