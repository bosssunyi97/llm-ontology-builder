package com.cmict.dbapi.model.ao;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 指标数据绑定 查询参数
 *
 * @author lingma
 * @version 2025/12/16
 * @since 2025/12/16
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class IndicatorDatabindingParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "所属主题主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "所属指标主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long indicatorId;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标数据来源：人工录入统计计算")
    private String dataSource;

    @Schema(description = "指标类型：单值数据，多行数据")
    private String indicatorType;

    @Schema(description = "挂接状态（未挂接 已挂接）")
    private String hookStatus;

    @Schema(description = "创建开始时间")
    private String createdStartTime;

    @Schema(description = "创建结束时间")
    private String createdEndTime;
}