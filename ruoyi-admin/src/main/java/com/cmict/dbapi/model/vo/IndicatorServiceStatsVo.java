package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 指标服务统计响应模型
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Data
@Schema(description = "指标服务统计响应模型")
public class IndicatorServiceStatsVo {

    @Schema(description = "指标数据挂接统计", requiredMode = Schema.RequiredMode.REQUIRED)
    private IndicatorConnectionsStats indicatorConnections;

    @Schema(description = "指标服务调用统计", requiredMode = Schema.RequiredMode.REQUIRED)
    private IndicatorCallsStats indicatorCalls;

    @Data
    @Schema(description = "指标数据挂接统计信息")
    public static class IndicatorConnectionsStats {

        @Schema(description = "总挂接数量", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer total;

        @Schema(description = "已挂接数量", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer connected;

        @Schema(description = "已挂接占比", example = "40.0%", requiredMode = Schema.RequiredMode.REQUIRED)
        private String connectedPercent;

        @Schema(description = "未挂接数量", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer unconnected;

        @Schema(description = "未挂接占比", example = "20.0%", requiredMode = Schema.RequiredMode.REQUIRED)
        private String unconnectedPercent;

        @Schema(description = "挂接进度", example = "80.0%", requiredMode = Schema.RequiredMode.REQUIRED)
        private String progress;
    }

    @Data
    @Schema(description = "指标服务调用统计信息")
    public static class IndicatorCallsStats {

        @Schema(description = "总调用次数", example = "15000", requiredMode = Schema.RequiredMode.REQUIRED)
        private Integer total;

        @Schema(description = "近6个月调用次数", requiredMode = Schema.RequiredMode.REQUIRED)
        private List<Map<String, Long>> monthlyCalls;
    }
}