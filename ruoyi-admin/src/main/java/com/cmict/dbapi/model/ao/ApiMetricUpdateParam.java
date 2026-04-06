package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 更新指标请求参数
 *
 * @author system
 * @since 2025-12-16
 */
@Data
@Schema(name = "ApiMetricUpdateParam", description = "更新指标请求参数")
public class ApiMetricUpdateParam {

    @NotNull(message = "指标ID不能为空")
    @Schema(description = "指标ID")
    private Long id;

    @Schema(description = "所属主题ID")
    private Long catalogId;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标编码")
    private String metricCode;

    @Schema(description = "指标定义（描述）")
    private String metricDefinition;

    @Schema(description = "指标单位")
    private String metricUnit;

    @Schema(description = "指标数据来源编码：STATISTIC_CALCULATION-统计计算，MANUAL_INPUT-人工录入", example = "STATISTIC_CALCULATION")
    private String dataSource;

    @Schema(description = "指标类型编码：SINGLE_LEVEL-单级指标，MULTI_LEVEL-多行指标", example = "SINGLE_LEVEL")
    private String metricType;
}