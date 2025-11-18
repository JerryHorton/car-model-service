package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.series.adapter.repository.ICarModelRepository;
import cn.cug.sxy.domain.series.model.entity.CarModelEntity;
import cn.cug.sxy.domain.series.model.valobj.*;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/22 13:51
 * @Description 车型查询服务实现类
 * @Author jerryhotton
 */

@Service
public class CarModelQueryService implements ICarModelQueryService {

    private final ICarModelRepository carModelRepository;

    public CarModelQueryService(ICarModelRepository carModelRepository) {
        this.carModelRepository = carModelRepository;
    }

    @Override
    public CarModelEntity getById(ModelId modelId) {
        Optional<CarModelEntity> carModelEntityOpt = carModelRepository.findById(modelId);
        return carModelEntityOpt.orElse(null);
    }

    @Override
    public CarModelPage queryPage(SeriesId seriesId, String code, String nameKeyword, String descriptionKeyword, String brand, String powerType, String status, int pageNo, int pageSize) {
        return carModelRepository.queryPage(seriesId, code, nameKeyword, descriptionKeyword, brand, powerType, status, pageNo, pageSize);
    }

    @Override
    public List<CarModelEntity> getBySeriesId(SeriesId seriesId) {
        return carModelRepository.findBySeriesId(seriesId);
    }

    @Override
    public List<CarModelEntity> getAll() {
        return carModelRepository.findAll();
    }

    @Override
    public boolean isCodeExists(ModelCode modelCode) {
        return carModelRepository.existsByCode(modelCode);
    }

}
