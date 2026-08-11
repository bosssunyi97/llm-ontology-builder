package com.cmict.model.entity;

import cn.hutool.core.date.DatePattern;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.spring.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * 模型配置实体类
 * 支持 LLM / Embedding / Rerank / TTS / STT 等多种模型类型
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("model_config")
public class ModelConfig extends Model<ModelConfig> {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "模型显示名称")
    private String modelName;

    @Schema(description = "模型类型：LLM/EMBEDDING/RERANK/TTS/STT")
    private String modelType;

    @Schema(description = "模型编码，调用时传给API的model参数，如 deepseek-chat")
    private String modelCode;

    @Schema(description = "服务商：openai/azure/ollama/custom等")
    private String provider;

    @Schema(description = "API 地址")
    private String baseUrl;

    @Schema(description = "API Key")
    private String apiKey;

    @Schema(description = "API版本，Azure等需要")
    private String apiVersion;

    @Schema(description = "最大输出token数")
    private Integer maxTokens;

    @Schema(description = "温度参数")
    private BigDecimal temperature;

    @Schema(description = "是否默认模型：0否 1是（同类型只能有一个默认）")
    private Integer isDefault;

    @Schema(description = "状态：0禁用 1启用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建者")
    private String createBy;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;

    @Schema(description = "更新者")
    private String updateBy;

    @Schema(description = "更新时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;

    @Override
    public Serializable pkVal() {
        return this.id;
    }
}
