package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.*;
import cn.cug.sxy.types.enums.Status;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/7/21 19:22
 * @Description 车型查询服务接口
 * @Author jerryhotton
 */

public interface ICarModelQueryService {

    /**
     * 根据车型ID查询车型
     *
     * @param modelId 车型ID
     * @return 车型实体，如果不存在则返回空
     */
    CarModelEntity getById(ModelId modelId);

    /**
     * 根据车型系列ID分页查询车型
     *
     * @param seriesId            车型系列ID
     * @param code                车型编码
     * @param nameKeyword         车型名称关键词（部分匹配）
     * @param descriptionKeyword  车型描述关键词（部分匹配）
     * @param brand               品牌
     * @param powerType           动力类型
     * @param status              车型状态
     * @param pageNo              页码
     * @param pageSize            每页数量
     * @return 车型分页结果
     */
    CarModelPage queryPage(SeriesId seriesId, String code, String nameKeyword, String descriptionKeyword, String brand, String powerType, String status, int pageNo, int pageSize);


    /**
     * 根据车型系列ID查询车型列表
     *
     * @param seriesId 车型系列ID
     * @return 车型实体列表
     */
    List<CarModelEntity> getBySeriesId(SeriesId seriesId);

    /**
     * 查询所有车型
     *
     * @return 车型实体列表
     */
    List<CarModelEntity> getAll();

    /**
     * 检查车型编码是否已存在
     *
     * @param modelCode 车型编码
     * @return 是否已存在
     */
    boolean isCodeExists(ModelCode modelCode);

}
