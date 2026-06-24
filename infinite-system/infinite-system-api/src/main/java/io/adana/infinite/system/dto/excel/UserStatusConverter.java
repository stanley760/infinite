package io.adana.infinite.system.dto.excel;

import cn.idev.excel.converters.Converter;
import cn.idev.excel.metadata.GlobalConfiguration;
import cn.idev.excel.metadata.data.ReadCellData;
import cn.idev.excel.metadata.data.WriteCellData;
import cn.idev.excel.metadata.property.ExcelContentProperty;

/**
 * 用户状态 Excel 转换器
 *
 * <p>用于 Excel 导入导出时的状态转换
 */
public class UserStatusConverter implements Converter<Integer> {

    @Override
    public Class<?> supportJavaTypeKey() {
        return Integer.class;
    }

    @Override
    public WriteCellData<?> convertToExcelData(
            Integer value,
            ExcelContentProperty contentProperty,
            GlobalConfiguration globalConfiguration) {
        if (value == null) {
            return new WriteCellData<>("");
        }
        String text =
                switch (value) {
                    case 0 -> "禁用";
                    case 1 -> "启用";
                    case 2 -> "锁定";
                    default -> "未知";
                };
        return new WriteCellData<>(text);
    }

    @Override
    public Integer convertToJavaData(
            ReadCellData<?> cellData,
            ExcelContentProperty contentProperty,
            GlobalConfiguration globalConfiguration) {
        String value = cellData.getStringValue();
        if (value == null || value.isEmpty()) {
            // 默认启用
            return 1;
        }
        return switch (value) {
            case "禁用" -> 0;
            case "启用" -> 1;
            case "锁定" -> 2;
            default -> 1;
        };
    }
}
