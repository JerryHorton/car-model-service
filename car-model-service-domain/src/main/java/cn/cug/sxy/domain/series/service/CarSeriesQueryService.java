package cn.cug.sxy.domain.series.service;

import cn.cug.sxy.domain.series.adapter.repository.ICarSeriesRepository;
import cn.cug.sxy.domain.series.model.entity.CarSeriesEntity;
import cn.cug.sxy.domain.series.model.valobj.Brand;
import cn.cug.sxy.domain.series.model.valobj.CarSeriesPage;
import cn.cug.sxy.domain.series.model.valobj.SeriesCode;
import cn.cug.sxy.domain.series.model.valobj.SeriesId;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * @version 1.0
 * @Date 2025/7/21 16:01
 * @Description 车系查询服务实现
 * @Author jerryhotton
 */

@Service
public class CarSeriesQueryService implements ICarSeriesQueryService {

    private final ICarSeriesRepository carSeriesRepository;

    public CarSeriesQueryService(ICarSeriesRepository carSeriesRepository) {
        this.carSeriesRepository = carSeriesRepository;
    }

    @Override
    public CarSeriesEntity getById(SeriesId seriesId) {
        Optional<CarSeriesEntity> carSeriesEntityOpt = carSeriesRepository.findById(seriesId);
        return carSeriesEntityOpt.orElse(null);
    }

    @Override
    public CarSeriesPage queryPage(SeriesCode code, Brand brand, String seriesName, String description, Integer pageNo, Integer pageSize) {
        return carSeriesRepository.queryPage(code, brand, seriesName, description, pageNo, pageSize);
    }

    @Override
    public List<CarSeriesEntity> getAll() {
        return carSeriesRepository.findAll();
    }

    @Override
    public boolean isCodeExists(SeriesCode seriesCode) {
        return carSeriesRepository.existsByCode(seriesCode);
    }

}
