package com.cmict.model.controller;

import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.model.entity.ModelChatMessage;
import com.cmict.model.entity.ModelChatSession;
import com.cmict.model.model.dto.ChatSendDTO;
import com.cmict.model.service.IModelChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;

/**
 * 模型对话接口
 */
@Tag(name = "模型对话")
@Validated
@RestController
@RequestMapping("/model/chat")
@RequiredArgsConstructor
public class ModelChatController extends BaseController {

    private final IModelChatService modelChatService;

    @Operation(summary = "发送消息（多轮对话）")
    @PostMapping("/send")
    public HttpResult<Map<String, Object>> send(@Valid @RequestBody ChatSendDTO dto) {
        return HttpResult.success(modelChatService.sendMessage(dto));
    }

    @Operation(summary = "流式发送消息（SSE，打字机效果）")
    @PostMapping(value = "/send/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter sendStream(@Valid @RequestBody ChatSendDTO dto) {
        return modelChatService.sendMessageStream(dto);
    }

    @Operation(summary = "获取当前用户的会话列表")
    @GetMapping("/sessions")
    public HttpResult<List<ModelChatSession>> sessions() {
        return HttpResult.success(modelChatService.listSessionsByCurrentUser());
    }

    @Operation(summary = "获取会话消息历史")
    @GetMapping("/messages")
    public HttpResult<List<ModelChatMessage>> messages(@RequestParam @NotBlank String sessionId) {
        return HttpResult.success(modelChatService.listMessages(sessionId));
    }

    @Operation(summary = "删除会话")
    @PostMapping("/delete")
    public HttpResult<Void> delete(@RequestParam @NotBlank String sessionId) {
        return convertBoolean(modelChatService.deleteSession(sessionId), "删除会话失败");
    }
}
