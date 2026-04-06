package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 新增指标请求参数
 *
 * @author system
 * @since 2025-12-16
 */
@Data
@Schema(name = "ApiMetricAddParam", description = "新增指标请求参数")
public class ApiMetricAddParam {

    @NotNull(message = "所属主题ID不能为空")
    @Schema(description = "所属主题ID")
    private Long catalogId;

    @NotBlank(message = "指标名称不能为空")
    @Schema(description = "指标名称")
    private String metricName;

    @NotBlank(message = "指标编码不能为空")
    @Schema(description = "指标编码")
    private String metricCode;

    @Schema(description = "指标定义（描述）")
    private String metricDefinition;

    @Schema(description = "指标单位")
    private String metricUnit;

    @NotBlank(message = "指标数据来源不能为空")
    @Schema(description = "指标数据来源编码：STATISTIC_CALCULATION-统计计算，MANUAL_INPUT-人工录入", example = "STATISTIC_CALCULATION")
    private String dataSource;

    @NotBlank(message = "指标类型不能为空")
    @Schema(description = "指标类型编码：SINGLE_LEVEL-单级指标，MULTI_LEVEL-多行指标", example = "SINGLE_LEVEL")
    private String metricType;
}