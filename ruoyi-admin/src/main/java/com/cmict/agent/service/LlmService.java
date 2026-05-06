package com.cmict.agent.service;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class LlmService {

    @Resource
    private ChatClient chatClient;

    @Value("${agent.llm.timeout-seconds:120}")
    private long llmTimeoutSeconds;

    @Value("${agent.llm.retry-times:1}")
    private long llmRetryTimes;

    @Value("${agent.llm.retry-backoff-seconds:1}")
    private long llmRetryBackoffSeconds;


    public String ask(String prompt, String question) {
        StringBuilder contentBuilder = new StringBuilder();
        this.chatClient.prompt(prompt)
                .user(question)
                .stream()
                .content()
                .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)))
                .retryWhen(buildRetrySpec())
                .doOnNext(chunk -> {
                    if (StrUtil.isBlank(chunk)) {
                        return;
                    }
                    contentBuilder.append(chunk);
                })
                .blockLast();
        return contentBuilder.toString();
    }

    public String askStream(String prompt, String question, Consumer<String> chunkConsumer) {
        StringBuilder contentBuilder = new StringBuilder();
        this.chatClient.prompt(prompt)
                .user(question)
                .stream()
                .content()
                .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)))
                .retryWhen(buildRetrySpec())
                .doOnNext(chunk -> {
                    if (StrUtil.isBlank(chunk)) {
                        return;
                    }
                    contentBuilder.append(chunk);
                    if (chunkConsumer != null) {
                        chunkConsumer.accept(chunk);
                    }
                })
                .blockLast();
        return contentBuilder.toString();
    }

    private Retry buildRetrySpec() {
        long retryTimes = Math.max(0, llmRetryTimes);
        long backoffSeconds = Math.max(1, llmRetryBackoffSeconds);
        return Retry.backoff(retryTimes, Duration.ofSeconds(backoffSeconds))
                .filter(this::isRetryableException);
    }

    private boolean isRetryableException(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        String msg = throwable.getMessage();
        if (StrUtil.isBlank(msg)) {
            return false;
        }
        String lower = msg.toLowerCase();
        return lower.contains("timeout")
                || lower.contains("timed out")
                || lower.contains("429")
                || lower.contains("502")
                || lower.contains("503")
                || lower.contains("504")
                || lower.contains("connection reset")
                || lower.contains("connection refused");
    }
}