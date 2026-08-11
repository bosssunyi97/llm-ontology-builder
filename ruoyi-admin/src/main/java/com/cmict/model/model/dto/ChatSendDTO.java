package com.cmict.model.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

/**
 * 发送对话消息 DTO
 */
@Data
public class ChatSendDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "会话ID，不传则创建新会话")
    private String sessionId;

    @Schema(description = "用户消息")
    @NotBlank(message = "消息内容不能为空")
    private String message;

    @Schema(description = "使用的模型ID，不传则使用该类型默认模型")
    private Long modelId;
}
