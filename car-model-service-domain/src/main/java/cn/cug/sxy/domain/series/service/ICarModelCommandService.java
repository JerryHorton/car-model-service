package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.ModelCode;
import cn.cug.sxy.domain.series.model.valobj.ModelId;
import cn.cug.sxy.domain.series.model.valobj.PowerType;
import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

/**
 * @version 1.0
 * @Date 2025/7/21 19:23
 * @Description 车型命令服务接口
 * @Author jerryhotton
 */

public interface ICarModelCommandService {

    /**
     * 创建车型
     *
     * @param bizId       业务ID（标识图标文件上传任务）
     * @param modelCode   车型编码
     * @param brand       品牌
     * @param powerType   动力类型
     * @param seriesId    车型系列ID
     * @param modelName   车型名称
     * @param file        车型图标文件
     * @param description 车型描述
     * @return 创建的车型实体
     * @throws IllegalArgumentException 如果车型编码已存在
     */
    CarModelEntity createCarModel(
            String bizId,
            ModelCode modelCode,
            Brand brand,
            PowerType powerType,
            SeriesId seriesId,
            String modelName,
            MultipartFile file,
            String description,
            String creator);

    /**
     * 创建车型草稿
     *
     * @param bizId       业务ID（标识图标文件上传任务）
     * @param modelCode   车型编码
     * @param brand       品牌
     * @param powerType   动力类型
     * @param seriesId    车型系列ID
     * @param modelName   车型名称
     * @param file        车型图标文件
     * @param description 车型描述
     * @param sessionId   会话ID
     * @param scopeId     作用域ID
     * @return 创建的车型实体
     * @throws IllegalArgumentException 如果车型编码已存在
     */
    CarModelEntity createCarModelDraft(
            String bizId,
            ModelCode modelCode,
            Brand brand,
            PowerType powerType,
            SeriesId seriesId,
            String modelName,
            MultipartFile file,
            String description,
            Long sessionId,
            String scopeId);

    /**
     * 上传车型图标
     *
     * @param carModelEntity 车型实体
     * @param file           车型图标文件
     */
    void uploadModelIcon(CarModelEntity carModelEntity, MultipartFile file);

    /**
     * 删除车型图标
     *
     * @param iconPath 图标路径
     * @return 是否删除成功
     */
    boolean deleteModelIcon(String iconPath);

    /**
     * 更新车型
     *
     * @param carModelEntity 车型实体
     * @return 更新数量
     * @throws IllegalArgumentException 如果车型不存在或车型编码已存在
     */
    int updateCarModel(CarModelEntity carModelEntity);

    /**
     * 更新车型（草稿状态）
     *
     * @param carModelEntity 车型实体
     * @param file           车型图标文件
     * @param sessionId      会话ID
     * @param scopeId        作用域ID
     * @return 更新后的车型实体
     * @throws IllegalArgumentException 如果车型不存在或车型编码已存在
     */
    CarModelEntity updateCarModelWithDraft(
            CarModelEntity carModelEntity,
            MultipartFile file,
            Long sessionId,
            String scopeId);

    /**
     * 发布车型
     * 只有待发布状态的车型才能发布
     *
     * @param modelId 车型ID
     * @return 发布后的车型实体
     * @throws IllegalArgumentException 如果车型不存在
     * @throws IllegalStateException    如果车型状态不是待发布
     */
    CarModelEntity enableCarModel(ModelId modelId);

    /**
     * 废止车型
     * 只有已发布状态的车型才能废止
     *
     * @param modelId 车型ID
     * @return 废止后的车型实体
     * @throws IllegalArgumentException 如果车型不存在
     * @throws IllegalStateException    如果车型状态不是已发布
     */
    CarModelEntity deprecateCarModel(ModelId modelId);

    /**
     * 删除车型
     * 只有待发布状态的车型才能删除
     *
     * @param modelId 车型ID
     * @return 是否删除成功
     * @throws IllegalArgumentException 如果车型不存在
     * @throws IllegalStateException    如果车型状态不是待发布
     */
    boolean removeCarModel(ModelId modelId);

    /**
     * 删除车型（草稿状态）
     *
     * @param modelId 车型ID
     * @return 是否删除成功
     */
    boolean deleteCarModelWithDraft(ModelId modelId);

    /**
     * 原子地占用编辑锁
     *
     * @param modelId 车型ID
     * @param editor  编辑人
     * @return 是否成功占用
     */
    boolean occupyAtomic(ModelId modelId, String editor);

    /**
     * 清除编辑人
     *
     * @param modelId 车型ID
     * @param editor  编辑人
     * @return 更新的记录数
     */
    int clearEditor(Long modelId, String editor);

}
