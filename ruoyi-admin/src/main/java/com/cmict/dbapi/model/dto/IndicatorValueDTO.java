package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 读取指标数据excel数据 数据传输类
 *
 * @author 刘增璐
 * @version 2025/12/17
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class IndicatorValueDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    @Schema(description = "维度名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String wdName;
    @Schema(description = "数量")
    private String indexValue;
}
