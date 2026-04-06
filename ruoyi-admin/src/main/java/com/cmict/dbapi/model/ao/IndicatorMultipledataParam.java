package com.cmict.dbapi.model.ao;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Date;

/**
 * 人工录入多行指标数据 查询参数
 *
 * @author lingma
 * @version 2025/12/17
 * @since 2025/12/17
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class IndicatorMultipledataParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "所属指标绑定主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long indicatorDatabindingId;

    @Schema(description = "数据维度")
    private String indicatorWd;

    @Schema(description = "创建开始时间")
    private Date createdStartTime;

    @Schema(description = "创建结束时间")
    private Date createdEndTime;
}