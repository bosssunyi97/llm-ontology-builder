package com.cmict.dbapi.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.entity.ServiceLog;
import com.cmict.dbapi.service.ServiceLogService;
import com.cmict.frame.core.model.HttpResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "服务日志管理")
@RestController
@RequestMapping("/service-log")
public class ServiceLogController {

    @Autowired
    private ServiceLogService serviceLogService;

    @Operation(summary = "获取所有服务日志")
    @GetMapping("/list")
    public HttpResult<List<ServiceLog>> getAllServiceLogs() {
        return HttpResult.success(serviceLogService.getAllServiceLogs());
    }

    @Operation(summary = "根据ID获取服务日志")
    @GetMapping("/{id}")
    public HttpResult<ServiceLog> getServiceLogById(
            @Parameter(description = "服务日志ID", required = true) @PathVariable Integer id) {
        return HttpResult.success(serviceLogService.getServiceLogById(id));
    }

    @Operation(summary = "添加服务日志")
    @PostMapping("/add")
    public HttpResult addServiceLog(
            @Parameter(description = "服务日志对象", required = true) @RequestBody ServiceLog serviceLog) {
        return HttpResult.success(serviceLogService.addServiceLog(serviceLog));
    }

    @Operation(summary = "更新服务日志")
    @PutMapping("/update")
    public HttpResult updateServiceLog(
            @Parameter(description = "服务日志对象", required = true) @RequestBody ServiceLog serviceLog) {
        return HttpResult.success(serviceLogService.updateServiceLog(serviceLog));
    }

    @Operation(summary = "删除服务日志")
    @DeleteMapping("/delete/{id}")
    public HttpResult deleteServiceLog(
            @Parameter(description = "服务日志ID", required = true) @PathVariable Integer id) {
        return HttpResult.success(serviceLogService.deleteServiceLog(id));
    }

    @Operation(summary = "根据条件分页获取服务日志列表")
    @GetMapping("/list-by-conditions")
    public HttpResult<IPage<ServiceLog>> getServiceLogsByConditions(
            @Parameter(description = "目录id") @RequestParam(required = false) String folderId,
            @Parameter(description = "服务名称") @RequestParam(required = false) String serviceName,
            @Parameter(description = "调用人员") @RequestParam(required = false) String user,
            @Parameter(description = "查询开始时间") @RequestParam(required = false) String startTime,
            @Parameter(description = "查询结束时间") @RequestParam(required = false) String endTime,
            @Parameter(description = "页码", required = true, schema = @Schema(defaultValue = "1"))
            @RequestParam(required = true) int page,
            @Parameter(description = "每页大小", required = true, schema = @Schema(defaultValue = "10"))
            @RequestParam(required = true) int size) {
        Page<ServiceLog> pageRequest = new Page<>(page, size);
        return HttpResult.success(serviceLogService.getServiceLogsByConditions(folderId, serviceName, user, startTime,
                endTime, pageRequest));
    }

    @Operation(summary = "获取监控数据")
    @GetMapping("/monitoring-data")
    public HttpResult<List<Map<String, Object>>> getMonitoringData(
            @Parameter(description = "查询开始时间") @RequestParam(required = false) String startTime,
            @Parameter(description = "查询结束时间") @RequestParam(required = false) String endTime) {
        return HttpResult.success(serviceLogService.getMonitoringData(startTime, endTime));
    }
}