package cn.cug.sxy.infrastructure.local.excel;

import cn.cug.sxy.domain.workhour.model.valobj.WorkHourFormatExcelData;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Row;

/**
 * @version 1.0
 * @Date 2025/10/15 10:00
 * @Description 工时模板Excel行解析器
 * @Author jerryhotton
 */

@Slf4j
public class WorkHourFormatExcelRowParser implements ExcelRowParser<WorkHourFormatExcelData> {

    @Override
    public WorkHourFormatExcelData parseRow(Row row, int rowNumber) {
        try {
            // 读取各列数据
            String code = ExcelUtils.getCellValueAsString(row.getCell(0));           // A列：工时代码
            String description = ExcelUtils.getCellValueAsString(row.getCell(1));    // B列：工时描述
            String type = ExcelUtils.getCellValueAsString(row.getCell(2));           // C列：工时类型
            // 如果工时代码为空，跳过该行
            if (code == null || code.trim().isEmpty()) {
                return null;
            }

            return WorkHourFormatExcelData.builder()
                    .code(code.trim())
                    .description(description != null ? description.trim() : "")
                    .type(type != null ? type.trim() : "")
                    .build();
        } catch (Exception e) {
            log.warn("读取第{}行数据失败: {}", rowNumber, e.getMessage());
            return null;
        }
    }

    @Override
    public int getColumnCount() {
        return 3; // 工时模板数据有3列
    }

}

