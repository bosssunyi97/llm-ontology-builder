package com.cmict.dbapi.model.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

/**
 * 指标视图对象VO
 *
 * @author system
 * @since 2025-12-16
 */
@Data
@Schema(name = "ApiMetricVO", description = "指标视图对象")
public class ApiMetricVO {

    @Schema(description = "主键ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "所属主题ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标编码")
    private String metricCode;

    @Schema(description = "指标定义（描述）")
    private String metricDefinition;

    @Schema(description = "指标单位")
    private String metricUnit;

    @Schema(description = "指标数据来源编码")
    private String dataSource;

    @Schema(description = "指标数据来源名称")
    private String dataSourceName;

    @Schema(description = "指标类型编码")
    private String metricType;

    @Schema(description = "指标类型名称")
    private String metricTypeName;

    @Schema(description = "创建时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @Schema(description = "修改时间")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @Schema(description = "创建人ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long creatorId;

    @Schema(description = "创建人名称")
    private String creator;

    @Schema(description = "修改人ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long modifierId;

    @Schema(description = "修改人名称")
    private String modifier;

    @Schema(description = "是否已关联指标数据绑定")
    private boolean hasIndicatorDataBinding;
}