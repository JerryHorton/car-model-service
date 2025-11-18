package cn.cug.sxy.infrastructure.local.excel;

import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatExcelData;
import cn.cug.sxy.domain.workhour.model.valobj.WorkHourType;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板数据验证器
 * @Author jerryhotton
 */

@Slf4j
public class WorkHourFormatDataValidator {

    /**
     * 验证工时模板数据
     *
     * @param data 工时模板Excel数据
     * @return 错误信息列表，如果为空则表示验证通过
     */
    public static List<String> validate(WorkHourFormatExcelData data) {
        List<String> errors = new ArrayList<>();

        // 验证工时代码
        if (data.getCode() == null || data.getCode().trim().isEmpty()) {
            errors.add("工时代码不能为空");
        }

        // 验证工时类型
        if (data.getType() == null || data.getType().trim().isEmpty()) {
            errors.add("工时类型不能为空");
        } else {
            try {
                WorkHourType.fromCode(data.getType());
            } catch (Exception e) {
                errors.add("工时类型无效，必须是 REPAIR 或 MAINTENANCE");
            }
        }

        return errors;
    }

}

