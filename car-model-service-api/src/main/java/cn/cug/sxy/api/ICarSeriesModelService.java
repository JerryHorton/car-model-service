package cn.cug.sxy.api;

import cn.cug.sxy.api.dto.*;
import cn.cug.sxy.api.response.Response;
import cn.cug.sxy.api.vo.*;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * @version 1.0
 * @Date 2025/8/8 16:31
 * @Description 车系车型服务接口
 * @Author jerryhotton
 */

public interface ICarSeriesModelService {

    /**
     * 创建车系
     *
     * @param requestDTO 创建车系请求DTO
     * @return 创建结果
     */
    Response<CarSeriesVO> createSeries(CarSeriesCreateRequestDTO requestDTO);

    /**
     * 创建车型
     *
     * @param requestDTO 创建车型请求DTO
     * @return 创建结果
     */
    Response<CarModelVO> createModel(CarModelCreateRequestDTO requestDTO);

    /**
     * 更新车系
     *
     * @param requestDTO 更新车系请求DTO
     * @return 更新结果
     */
    Response<CarSeriesVO> updateSeries(CarSeriesUpdateRequestDTO requestDTO);

    /**
     * 更新车型
     *
     * @param requestDTO 更新车型请求DTO
     * @return 更新结果
     */
    Response<CarModelVO> updateModel(CarModelUpdateRequestDTO requestDTO);

    /**
     * 查询所有车系
     *
     * @return 车系列表
     */
    Response<List<CarSeriesVO>> queryAllSeries();

    /**
     * 查询所有车型
     *
     * @return 车型列表
     */
    Response<List<CarModelVO>> queryAllModels();

    /**
     * 分页查询车系
     *
     * @param requestDTO 查询请求DTO
     * @return 车系分页结果
     */
    Response<CarSeriesPageVO> querySeriesPage(CarSeriesQueryRequestDTO requestDTO);

    /**
     * 分页查询车型
     *
     * @param requestDTO 查询请求DTO
     * @return 车型分页结果
     */
    Response<CarModelPageVO> queryModelPage(CarModelQueryRequestDTO requestDTO);

    /**
     * 根据车系ID查询车型
     *
     * @param seriesId 车系ID
     * @return 车型列表
     */
    Response<List<CarModelVO>> queryModelsBySeriesId(Long seriesId);

    /**
     * 查询车系草稿
     *
     * @param requestDTO 查询草稿请求DTO
     * @return 车系草稿分页结果
     */
    Response<CarSeriesDraftPageVO> queryCarSeriesDraft(EditDraftQueryRequestDTO requestDTO);

    /**
     * 查询车型草稿
     *
     * @param requestDTO 查询草稿请求DTO
     * @return 车型草稿分页结果
     */
    Response<CarModelDraftPageVO> queryCarModelDraft(EditDraftQueryRequestDTO requestDTO);

    /**
     * 删除车系
     *
     * @param seriesId 车系ID
     * @return 删除结果
     */
    Response<Boolean> deleteSeries(Long seriesId);

    /**
     * 删除车型
     *
     * @param modelId 车型ID
     * @return 删除结果
     */
    Response<Boolean> deleteModel(Long modelId);

}
