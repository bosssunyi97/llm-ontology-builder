package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * <p>
 * 首页统计数据响应模型
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Data
@Schema(description = "首页统计数据响应模型")
public class DashboardStatsVo {

    @Schema(description = "数据源统计信息", requiredMode = Schema.RequiredMode.REQUIRED)
    private DataSourceStatsVo dataSourceStats;

    @Schema(description = "主题目录统计信息", requiredMode = Schema.RequiredMode.REQUIRED)
    private ThemeCatalogStatsVo themeCatalogStats;

    @Schema(description = "指标定义统计信息", requiredMode = Schema.RequiredMode.REQUIRED)
    private IndicatorDefinitionStatsVo indicatorDefinitionStats;

    @Schema(description = "指标服务统计信息", requiredMode = Schema.RequiredMode.REQUIRED)
    private IndicatorServiceStatsVo indicatorServiceStats;
}