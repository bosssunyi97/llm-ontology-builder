package com.cmict.dbapi.excelaop;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 暂时没用
 */
@Service
public class ExcelExportService {

    public void exportToExcel(List<?> dataList, Class<?> clazz, OutputStream outputStream) {
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("数据");

            // 获取所有带注解的字段并排序
            List<Field> annotatedFields = getAnnotatedFields(clazz);

            // 创建表头
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = createHeaderStyle(workbook);

            for (int i = 0; i < annotatedFields.size(); i++) {
                Field field = annotatedFields.get(i);
                ExcelColumn annotation = field.getAnnotation(ExcelColumn.class);
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(annotation.header());
                cell.setCellStyle(headerStyle);
            }

            // 填充数据
            CellStyle dataStyle = createDataStyle(workbook);
            for (int i = 0; i < dataList.size(); i++) {
                Row dataRow = sheet.createRow(i + 1);
                Object item = dataList.get(i);

                for (int j = 0; j < annotatedFields.size(); j++) {
                    Field field = annotatedFields.get(j);
                    field.setAccessible(true);
                    Cell cell = dataRow.createCell(j);

                    try {
                        Object value = field.get(item);
                        if (value != null) {
                            cell.setCellValue(value.toString());
                        }
                        cell.setCellStyle(dataStyle);
                    } catch (IllegalAccessException e) {
                        e.printStackTrace();
                    }
                }
            }

            // 自动调整列宽
            for (int i = 0; i < annotatedFields.size(); i++) {
                sheet.autoSizeColumn(i);
                // 适当增加列宽，避免内容显示不全
                sheet.setColumnWidth(i, sheet.getColumnWidth(i) * 12 / 10);
            }

            // 写入输出流
            workbook.write(outputStream);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 12);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private CellStyle createDataStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        style.setAlignment(HorizontalAlignment.LEFT);
        style.setVerticalAlignment(VerticalAlignment.CENTER);
        style.setWrapText(true);
        return style;
    }

    private List<Field> getAnnotatedFields(Class<?> clazz) {
        List<Field> fields = new ArrayList<>();
        for (Field field : clazz.getDeclaredFields()) {
            if (field.isAnnotationPresent(ExcelColumn.class)) {
                fields.add(field);
            }
        }

        // 按 order 注解值排序
        fields.sort(Comparator.comparingInt(f -> f.getAnnotation(ExcelColumn.class).order()));
        return fields;
    }
}