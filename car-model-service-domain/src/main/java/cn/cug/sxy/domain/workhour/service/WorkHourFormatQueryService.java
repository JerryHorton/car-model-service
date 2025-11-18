package cn.cug.sxy.domain.workhour.service;

import cn.cug.sxy.domain.workhour.adapter.repository.IWorkHourFormatRepository;
import cn.cug.sxy.domain.workhour.model.entity.WorkHourFormatEntity;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatId;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatPage;
import cn.cug.sxy.types.enums.Status;
import org.springframework.stereotype.Service;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板查询服务实现
 * @Author jerryhotton
 */

@Service
public class WorkHourFormatQueryService implements IWorkHourFormatQueryService {

    private final IWorkHourFormatRepository workHourFormatRepository;

    public WorkHourFormatQueryService(IWorkHourFormatRepository workHourFormatRepository) {
        this.workHourFormatRepository = workHourFormatRepository;
    }

    @Override
    public WorkHourFormatEntity queryById(WorkHourFormatId workHourFormatId) {
        return workHourFormatRepository.findById(workHourFormatId).orElse(null);
    }

    @Override
    public WorkHourFormatPage queryPage(String description, String codeKeyword, String type, Status status, Integer pageNo, Integer pageSize) {
        return workHourFormatRepository.queryPage(description, codeKeyword, type, status, pageNo, pageSize);
    }

    @Override
    public byte[] getWorkHourFormatTemplate() {
        return workHourFormatRepository.getWorkHourFormatTemplate();
    }

}

