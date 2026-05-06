package com.cmict.agent.controller;

import com.cmict.agent.service.DatabaseMetadataTool;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.core.model.HttpResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Agent 侧数据源管理接口。
 */
@Tag(name = "Agent数据源管理")
@Validated
@RestController
@RequestMapping("/agent/datasource")
public class AgentDataSourceController {

    @Autowired
    private IDataSourceService dataSourceService;

    @Autowired
    private DatabaseMetadataTool databaseMetadataTool;

    @Resource(name = "agentAsyncExecutor")
    private Executor agentAsyncExecutor;

    @Operation(summary = "抽取数据源元数据并生成大模型分析素材")
    @PostMapping("/metadata/extract")
    public HttpResult<DatabaseMetadataTool.ExtractTraceResult> extractMetadata(
            @Valid @RequestBody ExtractMetadataReq req) {
        DataSource dataSource = dataSourceService.getById(req.getDsId());
        if (dataSource == null) {
            return HttpResult.error("数据源不存在：" + req.getDsId());
        }
        DatabaseMetadataTool.ExtractTraceResult traceResult =
                databaseMetadataTool.extractForLlmWithTrace(dataSource, req.getSampleRows());
        return HttpResult.success(traceResult);
    }

    @Operation(summary = "抽取数据源元数据（SSE流式输出）")
    @PostMapping(value = "/metadata/extract/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter extractMetadataStream(@Valid @RequestBody ExtractMetadataReq req) {
        SseEmitter emitter = new SseEmitter(0L);
        DataSource dataSource = dataSourceService.getById(req.getDsId());
        if (dataSource == null) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("message", "数据源不存在：" + req.getDsId());
            sendEventQuietly(emitter, "error", error);
            emitter.complete();
            return emitter;
        }

        CompletableFuture.runAsync(() -> {
            try {
                databaseMetadataTool.extractForLlmWithTraceStreaming(dataSource, req.getSampleRows(), (eventName, payload) ->
                        sendEventQuietly(emitter, eventName, payload));
                sendEventQuietly(emitter, "done", "已完成");
                emitter.complete();
            } catch (Exception e) {
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("message", e.getMessage());
                sendEventQuietly(emitter, "error", error);
                emitter.complete();
            }
        }, agentAsyncExecutor);
        return emitter;
    }

    private void sendEventQuietly(SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload));
        } catch (IOException ignored) {
        }
    }

    @Data
    public static class ExtractMetadataReq {
        @NotBlank(message = "数据源ID不能为空")
        private String dsId;

        @Min(value = 1, message = "每表采样行数必须大于0")
        private Integer sampleRows = 5;

        public int getSampleRows() {
            return sampleRows == null ? 5 : sampleRows;
        }
    }
}
