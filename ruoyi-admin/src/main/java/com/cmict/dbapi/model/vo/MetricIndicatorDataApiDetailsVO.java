package com.cmict.dbapi.model.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 数据接口详情 数据展示类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class MetricIndicatorDataApiDetailsVO  {

    private static final long serialVersionUID = 1L;


    @Schema(description = "返回主键id-返回字符串", example = "12345611111")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;


    @Schema(description = "所属主题ID-返回字符串", example = "12345611111")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "所属主题名称")
    private String catalogName;

    @Schema(description = "所属主题编码")
    private String catalogCode;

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

    @Schema(description = "指标类型：SINGLE_LEVEL-单级指标，MULTI_LEVEL-多行指标")
    private String metricType;

    @Schema(description = "所属指标主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long metricId;

    @Schema(description = "录入指标值（单值/多行数据存储多条）")
    private String inputValue;

    @Schema(description = "挂接状态（未挂接 已挂接）")
    @TableField(value = "hook_status")
    private String hookStatus;

    @Schema(description = "备注字段")
    private String remark;

    @Schema(description = "接口相关数据")
    private DataApiDetails dataApiDetails;

}
