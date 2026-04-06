package com.cmict.dbapi.controller;

import com.cmict.dbapi.model.vo.*;
import com.cmict.dbapi.service.IDashboardService;
import com.cmict.dbapi.service.impl.DashboardServiceImpl;
import com.cmict.frame.core.model.HttpResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 * 首页仪表盘控制器
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Tag(name = "首页仪表盘控制器")
@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    @Autowired
    private IDashboardService dashboardService;

    @Operation(summary = "获取首页统计数据", description = "获取首页仪表盘的所有统计数据，包括数据源、主题目录、指标定义和指标服务等")
    @GetMapping("/stats")
    public HttpResult<DashboardStatsVo> getDashboardStats() {
        return HttpResult.success(dashboardService.getDashboardStats());
    }

    @Operation(summary = "获取接入数据源统计", description = "获取接入数据源的统计信息，包括总数和按数据库类型分类统计")
    @GetMapping("/data-sources")
    public HttpResult<DataSourceStatsVo> getDataSourceStats() {
        return HttpResult.success(dashboardService.getDataSourceStats());
    }

    @Operation(summary = "获取主题目录统计", description = "获取主题目录的统计信息，包括总数和状态分类统计")
    @GetMapping("/theme-catalogs")
    public HttpResult<ThemeCatalogStatsVo> getThemeCatalogStats() {
        return HttpResult.success(dashboardService.getThemeCatalogStats());
    }

    @Operation(summary = "获取指标定义统计", description = "获取指标定义的统计信息，包括总数、指标类型和维度统计")
    @GetMapping("/indicator-definitions")
    public HttpResult<IndicatorDefinitionStatsVo> getIndicatorDefinitionStats() {
        return HttpResult.success(dashboardService.getIndicatorDefinitionStats());
    }

    @Operation(summary = "获取指标服务统计【包括指标数据挂接和指标服务调用统计】", description = "获取指标服务的统计信息，包括指标数据挂接和指标服务调用统计")
    @GetMapping("/indicator-services")
    public HttpResult<IndicatorServiceStatsVo> getIndicatorServiceStats() {
        return HttpResult.success(dashboardService.getIndicatorServiceStats());
    }

    @Operation(summary = "清除仪表盘缓存", description = "手动清除仪表盘相关数据的缓存，数据将在下次请求时重新计算")
    @PostMapping("/clear-cache")
    public HttpResult<Boolean> clearDashboardCache() {
        try {
            // 通过反射调用缓存清理方法，避免直接类型转换
            if (dashboardService instanceof DashboardServiceImpl) {
                ((DashboardServiceImpl) dashboardService).clearDashboardCache();
                return HttpResult.success(true);
            } else {
                return HttpResult.error("当前服务实现不支持缓存清理");
            }
        } catch (Exception e) {
            return HttpResult.error("清除缓存失败: " + e.getMessage());
        }
    }
}