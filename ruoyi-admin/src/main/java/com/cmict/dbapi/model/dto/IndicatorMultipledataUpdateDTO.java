package com.cmict.dbapi.model.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 人工录入多行指标数据 更新传输类
 *
 * @author lingma
 * @version 2025/12/17
 * @since 2025/12/17
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class IndicatorMultipledataUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "主键ID不能为空")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "所属指标绑定主键", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull(message = "所属指标绑定主键不能为空")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long indicatorDatabindingId;

    @Schema(description = "录入指标值（单值/多行数据存储多条）", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "录入指标值不能为空")
    private String inputValue;

    @Schema(description = "数据维度")
    private String indicatorWd;
}