package com.cmict.dbapi.service;

import com.cmict.dbapi.model.vo.*;

/**
 * <p>
 * 首页仪表盘服务接口
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
public interface IDashboardService {

    /**
     * 获取首页全部统计数据
     * @return 统计信息
     */
    DashboardStatsVo getDashboardStats();

    /**
     * 获取接入数据源统计
     * @return 数据源统计信息
     */
    DataSourceStatsVo getDataSourceStats();

    /**
     * 获取主题目录统计
     * @return 主题目录统计信息
     */
    ThemeCatalogStatsVo getThemeCatalogStats();

    /**
     * 获取指标定义统计
     * @return 指标定义统计信息
     */
    IndicatorDefinitionStatsVo getIndicatorDefinitionStats();

    /**
     * 获取指标服务统计
     * @return 指标服务统计信息
     */
    IndicatorServiceStatsVo getIndicatorServiceStats();
}