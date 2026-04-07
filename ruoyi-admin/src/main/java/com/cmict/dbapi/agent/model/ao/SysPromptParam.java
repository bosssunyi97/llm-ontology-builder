package com.cmict.dbapi.agent.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 提示词查询条件
 */
@Data
public class SysPromptParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "提示词编码")
    private String promptCode;

    @Schema(description = "提示词名称")
    private String promptName;
}
