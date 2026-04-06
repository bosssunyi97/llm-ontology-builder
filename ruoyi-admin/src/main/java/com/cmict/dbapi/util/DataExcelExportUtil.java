package com.cmict.dbapi.util;

import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
public class DataExcelExportUtil {


    public static List<String> getStringValuesFromMap(List<Map<String, Object>> list, int index) {
        List<String> result = new ArrayList<>();

        // 检查列表是否为空或索引是否越界
        if (list == null || list.isEmpty() || index < 0 || index >= list.size()) {
            log.error("列表为空或索引超出范围!!!!!(代表查询出的数据为空List):{}",list);
            return result;
        }

        // 获取指定索引位置的 Map
        Map<String, Object> map = list.get(index);
        map.keySet().forEach(key ->  result.add((String) key));
        return result;
    }

    public static void exportToExcel(HttpServletResponse response, List<Map<String, Object>> dataList) throws IOException {
        List<String> stringValuesFromMap = getStringValuesFromMap(dataList, 0);
        log.info("stringValuesFromMap======================{}",stringValuesFromMap);
        // 设置响应头，告诉浏览器这是一个要下载的Excel文件

//        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setContentType("application/octet-stream");
        response.setCharacterEncoding("utf-8");
        response.addHeader("responseType","blob");
        response.setHeader("Access-Control-Expose-Headers", "Content-Disposition");
        response.setHeader("Content-Disposition", "attachment;filename=" +  URLEncoder.encode("数据导出", "UTF-8")+ ".xlsx");

//        response.setContentType("application/octet-stream");

        // 创建工作簿和工作表
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("数据列表");

        // 创建表头行
        Row headerRow = sheet.createRow(0);
//        String[] headers = {"字段1", "字段2", "字段3"}; // 根据你的数据模型调整表头
        for (int i = 0; i < stringValuesFromMap.size(); i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(stringValuesFromMap.get(i));
        }

        // 填充数据
        for (int i = 0; i < dataList.size(); i++) {
            Row row = sheet.createRow(i + 1);
            Map<String, Object> data = dataList.get(i);
            for (int j = 0; j < stringValuesFromMap.size(); j++ ) {
                row.createCell(j).setCellValue(data.get(stringValuesFromMap.get(j)).toString());
            }
        }
        // 自动调整列宽
        for (int i = 0; i < stringValuesFromMap.size(); i++) {
            sheet.autoSizeColumn(i);
        }
        // 写入响应输出流
        workbook.write(response.getOutputStream());
        workbook.close();
    }
}
