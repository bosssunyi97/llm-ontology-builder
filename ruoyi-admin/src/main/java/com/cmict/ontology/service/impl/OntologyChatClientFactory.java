package com.cmict.ontology.service.impl;

import cn.hutool.core.util.StrUtil;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.model.entity.ModelConfig;
import com.cmict.model.service.IModelConfigService;
import com.cmict.ontology.util.OntologyLlmStreamUtil;
import com.openai.core.Timeout;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 本体任务模型客户端：
 * - ChatClient：兼容旧调用
 * - stream()：原始 SSE，保证 reasoning_content / content 都能实时回调
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OntologyChatClientFactory {

    private final IModelConfigService modelConfigService;
    private final Map<String, ChatClient> chatClientCache = new ConcurrentHashMap<>();

    @Value("${ontology.llm.connect-timeout-seconds:60}")
    private long connectTimeoutSeconds;

    @Value("${ontology.llm.read-timeout-seconds:600}")
    private long readTimeoutSeconds;

    @Value("${ontology.llm.request-timeout-seconds:900}")
    private long requestTimeoutSeconds;

    public ModelConfig requireModel(Long modelId) {
        ModelConfig modelConfig = modelConfigService.getByIdRequired(modelId);
        if (modelConfig.getStatus() == null || modelConfig.getStatus() == 0) {
            throw new ParamErrorException("模型未启用，modelId=" + modelId);
        }
        return modelConfig;
    }

    public ChatClient getChatClient(Long modelId) {
        return getChatClient(modelId, false);
    }

    public ChatClient getChatClient(Long modelId, boolean disableThinking) {
        ModelConfig modelConfig = requireModel(modelId);
        String cacheKey = modelId + ":" + (disableThinking ? "nothink" : "think");
        return chatClientCache.computeIfAbsent(cacheKey, k -> buildChatClient(modelConfig, disableThinking));
    }

    public OntologyLlmStreamUtil.StreamResult stream(Long modelId,
                                                     boolean disableThinking,
                                                     String systemPrompt,
                                                     String userMessage,
                                                     OntologyLlmStreamUtil.TokenSink sink) {
        return stream(modelId,
                OntologyLlmStreamUtil.StreamOptions.builder()
                        .disableThinking(disableThinking)
                        .reasoningEffort(disableThinking ? null : "low")
                        .requestTimeoutSeconds(requestTimeoutSeconds)
                        .build(),
                systemPrompt, userMessage, sink);
    }

    public OntologyLlmStreamUtil.StreamResult stream(Long modelId,
                                                     OntologyLlmStreamUtil.StreamOptions options,
                                                     String systemPrompt,
                                                     String userMessage,
                                                     OntologyLlmStreamUtil.TokenSink sink) {
        ModelConfig model = requireModel(modelId);
        OntologyLlmStreamUtil.StreamOptions opt = options != null ? options
                : OntologyLlmStreamUtil.StreamOptions.builder()
                .requestTimeoutSeconds(requestTimeoutSeconds)
                .reasoningEffort("low")
                .build();
        if (opt.getRequestTimeoutSeconds() <= 0) {
            opt = OntologyLlmStreamUtil.StreamOptions.builder()
                    .disableThinking(opt.isDisableThinking())
                    .reasoningEffort(opt.getReasoningEffort())
                    .maxTokens(opt.getMaxTokens())
                    .requestTimeoutSeconds(requestTimeoutSeconds)
                    .build();
        }
        return OntologyLlmStreamUtil.streamFull(model, systemPrompt, userMessage, opt, sink);
    }

    public void invalidate(Long modelId) {
        chatClientCache.keySet().removeIf(k -> k.startsWith(modelId + ":"));
    }

    private ChatClient buildChatClient(ModelConfig modelConfig, boolean disableThinking) {
        Duration requestTimeout = Duration.ofSeconds(Math.max(120, requestTimeoutSeconds));
        log.info("构建本体 ChatClient，modelId={}, modelCode={}, disableThinking={}, requestTimeout={}s",
                modelConfig.getId(), modelConfig.getModelCode(), disableThinking, requestTimeout.toSeconds());

        OpenAiChatOptions.Builder optionsBuilder = OpenAiChatOptions.builder()
                .baseUrl(modelConfig.getBaseUrl())
                .apiKey(StrUtil.blankToDefault(modelConfig.getApiKey(), "none"))
                .model(modelConfig.getModelCode())
                .temperature(modelConfig.getTemperature() != null
                        ? modelConfig.getTemperature().doubleValue() : 0.3)
                .maxTokens(modelConfig.getMaxTokens() != null
                        ? modelConfig.getMaxTokens() : 8192)
                .timeout(requestTimeout);

        if (disableThinking) {
            optionsBuilder.extraBody(Map.of("thinking", Map.of("type", "disabled")));
        }

        Timeout httpTimeout = Timeout.builder()
                .connect(Duration.ofSeconds(Math.max(10, connectTimeoutSeconds)))
                .read(Duration.ofSeconds(Math.max(60, readTimeoutSeconds)))
                .write(Duration.ofSeconds(Math.max(60, readTimeoutSeconds)))
                .request(requestTimeout)
                .build();

        OpenAiChatModel chatModel = OpenAiChatModel.builder()
                .options(optionsBuilder.build())
                .httpClientBuilderCustomizer(builder -> builder.timeout(httpTimeout))
                .build();

        return ChatClient.builder(chatModel).build();
    }
}
