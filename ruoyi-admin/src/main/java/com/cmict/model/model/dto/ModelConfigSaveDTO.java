package com.cmict.model.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 模型配置 新增/更新 DTO
 */
@Data
public class ModelConfigSaveDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID（更新时必传）")
    private Long id;

    @Schema(description = "模型显示名称")
    @NotBlank(message = "模型名称不能为空")
    private String modelName;

    @Schema(description = "模型类型：LLM/EMBEDDING/RERANK/TTS/STT")
    @NotBlank(message = "模型类型不能为空")
    private String modelType;

    @Schema(description = "模型编码，如 deepseek-chat、text-embedding-ada-002")
    @NotBlank(message = "模型编码不能为空")
    private String modelCode;

    @Schema(description = "服务商：openai/azure/ollama/custom")
    private String provider;

    @Schema(description = "API 地址")
    @NotBlank(message = "API地址不能为空")
    private String baseUrl;

    @Schema(description = "API Key")
    private String apiKey;

    @Schema(description = "API版本")
    private String apiVersion;

    @Schema(description = "最大输出token数，默认8192")
    private Integer maxTokens;

    @Schema(description = "温度参数，默认0.7")
    private BigDecimal temperature;

    @Schema(description = "是否设为该类型默认模型：0否 1是")
    @NotNull(message = "是否默认不能为空")
    private Integer isDefault;

    @Schema(description = "状态：0禁用 1启用")
    @NotNull(message = "状态不能为空")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
