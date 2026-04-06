package com.cmict.dbapi.model.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 指标数据绑定 实体类
 *
 * @author liuzenglu
 * @version 2025/12/16
 * @since 2025/12/16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@Schema(name = "IndicatorDatabindingVO对象", description = "指标数据挂接VO")
public class IndicatorDatabindingVO extends Model<IndicatorDatabindingVO> {

    private static final long serialVersionUID = 1L;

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

    @Schema(description = "指标数据来源：STATISTIC_CALCULATION-统计计算，MANUAL_INPUT-人工录入")
    private String dataSource;
    @Schema(description = "指标数据来源名称")
    private String dataSourceName;
    @Schema(description = "指标类型：SINGLE_LEVEL-单级指标，MULTI_LEVEL-多行指标")
    private String metricType;
    @Schema(description = "指标类型名称")
    private String metricTypeName;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @Schema(description = "指标结果值")
    private String inputValue;

    @Schema(description = "挂接状态（未挂接 已挂接）")
    private String hookStatus;

    @Schema(description = "挂接状态（未挂接 已挂接）")
    private String hookStatusName;


}