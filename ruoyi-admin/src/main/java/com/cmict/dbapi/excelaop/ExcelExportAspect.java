package com.cmict.dbapi.excelaop;

import jakarta.servlet.http.HttpServletResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Method;
import java.net.URLEncoder;
import java.util.List;
/**
 * 暂时没用
 */
@Aspect
public class ExcelExportAspect {

    private final ExcelExportService excelExportService;

    public ExcelExportAspect(ExcelExportService excelExportService) {
        this.excelExportService = excelExportService;
    }

    @Around("@annotation(com.cmict.dbapi.excelaop.ExcelExport)")
    public Object around(ProceedingJoinPoint point) throws Throwable {
        // 获取方法签名和注解
        MethodSignature signature = (MethodSignature) point.getSignature();
        Method method = signature.getMethod();
        ExcelExport excelExport = method.getAnnotation(ExcelExport.class);

        // 获取响应对象
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletResponse response = attributes.getResponse();

        // 执行原方法获取数据
        List<?> dataList = (List<?>) point.proceed();

        // 如果没有数据，直接返回
        if (dataList == null || dataList.isEmpty()) {
            return dataList;
        }

        // 设置响应头
        setResponseHeader(response, excelExport.fileName());

        // 导出 Excel
        try (OutputStream os = response.getOutputStream()) {
            excelExportService.exportToExcel(dataList, excelExport.dataType(), os);
            os.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }

        // 返回 null，避免 Spring MVC 继续处理响应
        return null;
    }

    private void setResponseHeader(HttpServletResponse response, String fileName) {
        try {
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("utf-8");
            fileName = URLEncoder.encode(fileName,"UTF-8").replaceAll("\\+", "%20");
            response.setHeader("Content-disposition", "attachment;filename*=utf-8''" + fileName);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}    