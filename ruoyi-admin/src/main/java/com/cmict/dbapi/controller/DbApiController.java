package com.cmict.dbapi.controller;

import com.cmict.dbapi.service.IDbApiService;
import com.cmict.dbapi.service.ServiceLogService;
import com.cmict.dbapi.util.DataExcelExportUtil;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.annotation.scope.TenantScope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * @author wangzh
 * @version 2023/8/17
 * @since 2023/8/17
 */
@Tag(name = "数据接口")
@RestController
@Slf4j
@RequestMapping("/api")
@TenantScope(ignore = true)
public class DbApiController {

    @Autowired
    private IDbApiService iDbApiService;

    @Autowired
    private ServiceLogService logService;

    @Operation(summary = "通用GET接口")
    @GetMapping("/{code}")
    public HttpResult commonGetApi(@PathVariable String code, @RequestParam Map<String, Object> param,
            HttpServletRequest request) throws Exception {
        long startTime = System.currentTimeMillis();
        try {
            HttpResult result = HttpResult.success(iDbApiService.queryData(RequestMethod.GET, code, param, 0));
            logService.logRequest("GET", code, request, startTime, System.currentTimeMillis(), true, "success");
            return result;
        } catch (Exception e) {
            logService.logRequest("GET", code, request, startTime, System.currentTimeMillis(), false, e.getMessage());
            throw e;
        }
    }

    @Operation(summary = "通用POST接口")
    @PostMapping("/{code}")
    public HttpResult commonPostApi(@PathVariable String code, @RequestBody Map<String, Object> param,
            HttpServletRequest request) throws Exception {
        long startTime = System.currentTimeMillis();
        try {
            HttpResult result = HttpResult.success(iDbApiService.queryData(RequestMethod.POST, code, param, 0));
            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), true, "success");
            return result;
        } catch (Exception e) {
            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), false, e.getMessage());
            throw e;
        }
    }

    @Operation(summary = "匿名调用GET接口")
    @GetMapping("/anonymous/{code}")
    public HttpResult anonymousGetApi(@PathVariable String code, @RequestParam Map<String, Object> param,
            HttpServletRequest request) throws Exception {
        long startTime = System.currentTimeMillis();
        try {
            HttpResult result = HttpResult.success(iDbApiService.queryData(RequestMethod.GET, code, param, 1));
            logService.logRequest("GET", code, request, startTime, System.currentTimeMillis(), true, "success");
            return result;
        } catch (Exception e) {
            logService.logRequest("GET", code, request, startTime, System.currentTimeMillis(), false, e.getMessage());
            throw e;
        }
    }

    @Operation(summary = "匿名调用POST接口")
    @PostMapping("/anonymous/{code}")
    public HttpResult anonymousPostApi(@PathVariable String code, @RequestBody Map<String, Object> param,
            HttpServletRequest request) throws Exception {
        long startTime = System.currentTimeMillis();
        try {
            HttpResult result = HttpResult.success(iDbApiService.queryData(RequestMethod.POST, code, param, 1));
            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), true, "success");
            return result;
        } catch (Exception e) {
            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), false, e.getMessage());
            throw e;
        }
    }
    @Operation(summary = "匿名调用POST接口导出Excel")
    @GetMapping("/anonymous/excel/{code}")
    public void anonymousExcelApi(@PathVariable String code, @RequestParam Map<String, Object> param,
                                  HttpServletRequest request, HttpServletResponse response) throws Exception {
        log.info("请求是否能够进来-------------------request");
        long startTime = System.currentTimeMillis();
        try {
            List<Map<String,Object>> excelexport = iDbApiService.queryData(RequestMethod.POST, code, param, 1);
            log.info("查询出的数据为：{}",excelexport);

            //样例数据
//            String datademo = "[{\"cumulativeEnterpriseCount\": 477,\"ccoRiskDataMonth\": \"-\"},{\"cumulativeEnterpriseCount\": 1234,\"ccoRiskDataMonth\": \"dsfgdsg\"}]";
//            ObjectMapper objectMapper = new ObjectMapper();
//            List<Map<String, Object>> excelexport = objectMapper.readValue(
//                    datademo,
//                    new TypeReference<List<Map<String, Object>>>() {}
//            );

            DataExcelExportUtil.exportToExcel(response,excelexport);
            log.info("执行导出完成---");
            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), true, "success");
        } catch (Exception e) {
            log.info("执行导出出错---，{}",e.getMessage());
            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), false, e.getMessage());
            throw e;
        }
    }
//    @Operation(summary = "匿名调用POST接口导出Excel")
//    @PostMapping("/anonymous/excel/{code}")
//    public void anonymousExcelApi(@PathVariable String code, @RequestBody Map<String, Object> param,
//                                  HttpServletRequest request, HttpServletResponse response) throws Exception {
//        log.info("请求是否能够进来-------------------request");
//        long startTime = System.currentTimeMillis();
//        try {
//            List<Map<String,Object>> excelexport = iDbApiService.queryData(RequestMethod.POST, code, param, 1);
//            log.info("查询出的数据为：{}",excelexport);
//
//            //样例数据
////            String datademo = "[{\"cumulativeEnterpriseCount\": 477,\"ccoRiskDataMonth\": \"-\"},{\"cumulativeEnterpriseCount\": 1234,\"ccoRiskDataMonth\": \"dsfgdsg\"}]";
////            ObjectMapper objectMapper = new ObjectMapper();
////            List<Map<String, Object>> excelexport = objectMapper.readValue(
////                    datademo,
////                    new TypeReference<List<Map<String, Object>>>() {}
////            );
//
//            DataExcelExportUtil.exportToExcel(response,excelexport);
//            log.info("执行导出完成---");
//            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), true, "success");
//        } catch (Exception e) {
//            log.info("执行导出出错---，{}",e.getMessage());
//            logService.logRequest("POST", code, request, startTime, System.currentTimeMillis(), false, e.getMessage());
//            throw e;
//        }
//    }
}
