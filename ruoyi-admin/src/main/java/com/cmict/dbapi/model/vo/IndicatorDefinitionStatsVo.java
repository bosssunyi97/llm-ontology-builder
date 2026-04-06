package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * <p>
 * 指标定义统计响应模型
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Data
@Schema(description = "指标定义统计响应模型")
public class IndicatorDefinitionStatsVo {

    @Schema(description = "指标定义总数", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer total;

    @Schema(description = "按指标类型统计")
    private Map<String, CountPercentageStats> types;

    @Schema(description = "维度统计")
    private Map<String, CountPercentageStats> dimensionStats;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "数量占比统计信息")
    public static class CountPercentageStats {

        @Schema(description = "数据源数量", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long count;

        @Schema(description = "数据源占比", example = "33.3%", requiredMode = Schema.RequiredMode.REQUIRED)
        private String percentage;
    }

}