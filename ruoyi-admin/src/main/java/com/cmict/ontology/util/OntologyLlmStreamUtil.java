package com.cmict.ontology.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.model.entity.ModelConfig;
import lombok.Builder;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * OpenAI 兼容 SSE 统一入口（对标 FastGPT：思考 / 回答分离）。
 * <p>
 * 兼容字段：
 * - delta.reasoning_content / reasoningContent / reasoning / reasoning_text
 * - delta.content
 * - choice.finish_reason
 * <p>
 * 关键点：推理模型会把 completion token 花在 thinking 上；max_tokens 太小时
 * 可能 HTTP 200 但 content 为空。此处统一抬高 token、可配 reasoning_effort，
 * 并在 content 为空时把 thinking 提升为回答（保证下游可落库/可继续）。
 */
@Slf4j
public final class OntologyLlmStreamUtil {

    /** 本体任务默认下限：避免 8k 被思考吃光 */
    public static final int DEFAULT_MIN_MAX_TOKENS = 32768;

    private OntologyLlmStreamUtil() {
    }

    public interface TokenSink {
        void onThinking(String delta);

        void onContent(String delta);
    }

    @Getter
    @Builder
    public static final class StreamOptions {
        /** true = thinking.type=disabled */
        private final boolean disableThinking;
        /** low / high / max；null 表示不传（用服务商默认） */
        private final String reasoningEffort;
        /** 覆盖模型配置的 max_tokens；null 则取模型配置并与下限取 max */
        private final Integer maxTokens;
        private final long requestTimeoutSeconds;

        public static StreamOptions defaults() {
            return StreamOptions.builder()
                    .disableThinking(false)
                    .reasoningEffort("low")
                    .requestTimeoutSeconds(900)
                    .build();
        }
    }

    @Getter
    public static final class StreamResult {
        private final String content;
        private final String thinking;
        private final String finishReason;
        /** content 为空时是否用 thinking 兜底填充 */
        private final boolean promotedFromThinking;

        public StreamResult(String content, String thinking, String finishReason, boolean promotedFromThinking) {
            this.content = content == null ? "" : content;
            this.thinking = thinking == null ? "" : thinking;
            this.finishReason = finishReason;
            this.promotedFromThinking = promotedFromThinking;
        }

        public boolean hasAnswer() {
            return StrUtil.isNotBlank(content);
        }
    }

    public static StreamResult streamFull(ModelConfig model,
                                          String systemPrompt,
                                          String userMessage,
                                          boolean disableThinking,
                                          long requestTimeoutSeconds,
                                          TokenSink sink) {
        return streamFull(model, systemPrompt, userMessage,
                StreamOptions.builder()
                        .disableThinking(disableThinking)
                        .reasoningEffort(disableThinking ? null : "low")
                        .requestTimeoutSeconds(requestTimeoutSeconds)
                        .build(),
                sink);
    }

    public static StreamResult streamFull(ModelConfig model,
                                          String systemPrompt,
                                          String userMessage,
                                          StreamOptions options,
                                          TokenSink sink) {
        StreamOptions opt = options != null ? options : StreamOptions.defaults();
        StringBuilder content = new StringBuilder();
        StringBuilder thinking = new StringBuilder();
        AtomicReference<String> finishReason = new AtomicReference<>();

        String url = buildChatCompletionsUrl(model.getBaseUrl());
        int maxTokens = resolveMaxTokens(model, opt.getMaxTokens());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model.getModelCode());
        body.put("stream", true);
        body.put("temperature", model.getTemperature() != null ? model.getTemperature().doubleValue() : 0.3);
        body.put("max_tokens", maxTokens);

        List<Map<String, String>> messages = new ArrayList<>();
        if (StrUtil.isNotBlank(systemPrompt)) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }
        messages.add(Map.of("role", "user", "content", userMessage));
        body.put("messages", messages);

        if (opt.isDisableThinking()) {
            body.put("thinking", Map.of("type", "disabled"));
        } else {
            // DeepSeek 等：显式开启，并尽量压低思考占用，给最终回答留 token
            body.put("thinking", Map.of("type", "enabled"));
            if (StrUtil.isNotBlank(opt.getReasoningEffort())) {
                body.put("reasoning_effort", opt.getReasoningEffort());
            }
        }

        String json = JSONUtil.toJsonStr(body);
        log.info("Ontology raw SSE start, model={}, url={}, disableThinking={}, effort={}, maxTokens={}, bodyChars={}",
                model.getModelCode(), url, opt.isDisableThinking(), opt.getReasoningEffort(), maxTokens, json.length());

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(60))
                .build();

        long timeoutSec = Math.max(120, opt.getRequestTimeoutSeconds() > 0 ? opt.getRequestTimeoutSeconds() : 900);
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(timeoutSec))
                .header("Authorization", "Bearer " + StrUtil.blankToDefault(model.getApiKey(), "none"))
                .header("Content-Type", "application/json")
                .header("Accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<InputStream> response = client.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() >= 400) {
                String err = new String(response.body().readAllBytes(), StandardCharsets.UTF_8);
                throw new IllegalStateException("LLM HTTP " + response.statusCode() + ": " + StrUtil.maxLength(err, 800));
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
                String line;
                int chunkCount = 0;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || !line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if (data.isEmpty()) {
                        continue;
                    }
                    if ("[DONE]".equals(data)) {
                        break;
                    }
                    chunkCount++;
                    applyDelta(data, thinking, content, finishReason, sink, chunkCount == 1);
                }
                log.info("Ontology raw SSE done, model={}, chunks={}, thinkingChars={}, contentChars={}, finishReason={}",
                        model.getModelCode(), chunkCount, thinking.length(), content.length(), finishReason.get());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LLM 流式调用被中断", e);
        } catch (Exception e) {
            throw new IllegalStateException("LLM 流式调用失败: " + e.getMessage(), e);
        }

        return normalize(content.toString(), thinking.toString(), finishReason.get(), sink);
    }

    /**
     * FastGPT 风格归一：必须有「回答」。若只有思考（常见于 max_tokens 被 CoT 吃光），提升为回答并回调一次 content。
     */
    public static StreamResult normalize(String rawContent, String rawThinking, String finishReason, TokenSink sink) {
        String content = StrUtil.nullToEmpty(rawContent);
        String thinking = StrUtil.nullToEmpty(rawThinking);
        boolean promoted = false;

        if (StrUtil.isBlank(content) && StrUtil.isNotBlank(thinking)) {
            log.warn("LLM content empty (finishReason={}), promote thinking({} chars) as answer",
                    finishReason, thinking.length());
            content = thinking;
            promoted = true;
            if (sink != null) {
                // 前端若此前只收到 thinking，补推一遍作为回答区
                sink.onContent(content);
            }
        }

        if (StrUtil.isBlank(content) && StrUtil.isBlank(thinking)) {
            throw new IllegalStateException("模型未返回任何内容" +
                    (StrUtil.isNotBlank(finishReason) ? "（finish_reason=" + finishReason + "）" : ""));
        }

        if ("length".equalsIgnoreCase(finishReason) && promoted) {
            log.warn("finish_reason=length：建议提高模型 max_tokens（当前思考已占满输出额度）");
        }

        return new StreamResult(content, thinking, finishReason, promoted);
    }

    private static int resolveMaxTokens(ModelConfig model, Integer override) {
        int configured = model.getMaxTokens() != null ? model.getMaxTokens() : DEFAULT_MIN_MAX_TOKENS;
        int base = override != null ? override : configured;
        return Math.max(base, DEFAULT_MIN_MAX_TOKENS);
    }

    private static void applyDelta(String data,
                                   StringBuilder thinking,
                                   StringBuilder content,
                                   AtomicReference<String> finishReason,
                                   TokenSink sink,
                                   boolean firstChunk) {
        JSONObject root;
        try {
            root = JSONUtil.parseObj(data);
        } catch (Exception e) {
            log.debug("skip non-json sse chunk: {}", StrUtil.maxLength(data, 120));
            return;
        }
        JSONArray choices = root.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            return;
        }
        JSONObject choice = choices.getJSONObject(0);
        String fr = choice.getStr("finish_reason");
        if (StrUtil.isNotBlank(fr)) {
            finishReason.set(fr);
        }

        JSONObject delta = choice.getJSONObject("delta");
        if (delta == null) {
            delta = choice.getJSONObject("message");
        }
        if (delta == null) {
            return;
        }

        String reason = firstNonBlank(
                delta.getStr("reasoning_content"),
                delta.getStr("reasoningContent"),
                delta.getStr("reasoning"),
                delta.getStr("reasoning_text"),
                // 少数网关把思考塞进 delta 的 nested 对象
                nestedStr(delta, "reasoning", "text"),
                nestedStr(delta, "reasoning", "content")
        );
        if (StrUtil.isNotEmpty(reason)) {
            thinking.append(reason);
            if (sink != null) {
                sink.onThinking(reason);
            }
        }

        String text = firstNonBlank(
                delta.getStr("content"),
                delta.getStr("text")
        );
        // content 有时是数组分段（OpenAI 新格式）
        if (StrUtil.isEmpty(text)) {
            text = extractArrayText(delta.get("content"));
        }
        if (StrUtil.isNotEmpty(text)) {
            content.append(text);
            if (sink != null) {
                sink.onContent(text);
            }
        }

        if (firstChunk && StrUtil.isAllBlank(reason, text)) {
            log.debug("first sse chunk has empty delta, raw={}", StrUtil.maxLength(data, 240));
        }
    }

    private static String nestedStr(JSONObject obj, String k1, String k2) {
        if (obj == null) return null;
        Object nested = obj.get(k1);
        if (!(nested instanceof JSONObject jo)) {
            return null;
        }
        return jo.getStr(k2);
    }

    private static String extractArrayText(Object contentNode) {
        if (!(contentNode instanceof JSONArray arr) || arr.isEmpty()) {
            return null;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < arr.size(); i++) {
            Object item = arr.get(i);
            if (item instanceof CharSequence cs) {
                sb.append(cs);
            } else if (item instanceof JSONObject jo) {
                String t = firstNonBlank(jo.getStr("text"), jo.getStr("content"));
                if (StrUtil.isNotEmpty(t)) {
                    sb.append(t);
                }
            }
        }
        return sb.length() == 0 ? null : sb.toString();
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String v : values) {
            if (StrUtil.isNotEmpty(v)) {
                return v;
            }
        }
        return null;
    }

    public static String buildChatCompletionsUrl(String baseUrl) {
        String base = StrUtil.blankToDefault(baseUrl, "").trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        if (base.endsWith("/chat/completions")) {
            return base;
        }
        if (base.endsWith("/v1")) {
            return base + "/chat/completions";
        }
        return base + "/v1/chat/completions";
    }
}
