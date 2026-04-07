package com.cmict.dbapi.agent.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新提示词 DTO
 */
@Data
public class SysPromptUpdateDTO {

    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    private Long id;

    @NotBlank(message = "提示词编码不能为空")
    @Size(max = 100, message = "提示词编码长度不能超过100")
    @Schema(description = "提示词编码（唯一）")
    private String promptCode;

    @NotBlank(message = "提示词名称不能为空")
    @Size(max = 200, message = "提示词名称长度不能超过200")
    @Schema(description = "提示词名称")
    private String promptName;

    @Schema(description = "提示词内容")
    private String promptContent;
}
