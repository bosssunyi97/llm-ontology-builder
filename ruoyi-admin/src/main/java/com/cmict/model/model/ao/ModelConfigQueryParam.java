package com.cmict.model.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 模型配置查询参数
 */
@Data
public class ModelConfigQueryParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "模型名称（模糊查询）")
    private String modelName;

    @Schema(description = "模型类型：LLM/EMBEDDING/RERANK/TTS/STT")
    private String modelType;

    @Schema(description = "状态：0禁用 1启用")
    private Integer status;
}
