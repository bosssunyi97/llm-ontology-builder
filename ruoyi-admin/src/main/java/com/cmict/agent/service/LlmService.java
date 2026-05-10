package com.cmict.agent.service;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class LlmService {

    @Resource
    private ChatModel chatModel;

    @Value("${agent.llm.timeout-seconds:120}")
    private long llmTimeoutSeconds;

    @Value("${agent.llm.retry-times:1}")
    private long llmRetryTimes;

    @Value("${agent.llm.retry-backoff-seconds:1}")
    private long llmRetryBackoffSeconds;

    /**
     * 连接最大空闲时间（毫秒），超过这个时间则重新创建连接
     * 默认 10 分钟 - 防止 LLM 服务端关闭连接
     */
    @Value("${agent.llm.connection-max-idle-ms:600000}")
    private long connectionMaxIdleMs;

    /**
     * 上次成功请求的时间戳
     */
    private final AtomicLong lastRequestTime = new AtomicLong();

    /**
     * 当前 ChatClient 实例（支持动态重新创建）
     */
    private volatile ChatClient currentChatClient;

//    /**
//     * 初始化 currentChatClient
//     */
//    @jakarta.annotation.PostConstruct
//    public void init() {
//
//        this.lastRequestTime.set(System.currentTimeMillis());
//    }

    /**
     * 验证连接是否有效，如果空闲时间过长则重新创建
     */
    private void ensureConnectionValid() {
        long currentTime = System.currentTimeMillis();
        long idleTime = currentTime - lastRequestTime.get();

        if (idleTime > connectionMaxIdleMs) {
            log.info("Connection idle for {}ms, exceeds max idle time {}ms. Recreating ChatClient.",
                    idleTime, connectionMaxIdleMs);
            try {
                // 重新创建 ChatClient（会创建新的连接）
                this.currentChatClient = ChatClient.builder(chatModel).build();
                log.info("ChatClient recreated successfully");
            } catch (Exception e) {
                log.error("Failed to recreate ChatClient", e);
                // 继续使用旧的 client，让后续的 retry 机制处理
            }
        }

        // 更新最后请求时间
        lastRequestTime.set(currentTime);
    }


    public String ask(String prompt, String question) {
        // 在请求前验证连接
        // ensureConnectionValid();
        this.currentChatClient = ChatClient.builder(chatModel).build();

        StringBuilder contentBuilder = new StringBuilder();
        try {
            currentChatClient.prompt(prompt)
                    .user(question)
                    .stream()
                    .content()
                    .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)))
                    .retryWhen(buildRetrySpec())
                    .doOnNext(chunk -> {
                        // 不要过滤掉空白字符！只过滤 null 和空字符串
                        if (chunk == null || chunk.isEmpty()) {
                            return;
                        }
                        contentBuilder.append(chunk);
                    })
                    .blockLast();
            return contentBuilder.toString();
        } catch (Exception e) {
            log.error("ask() failed, attempting to recreate connection", e);
            // 如果出现连接相关错误，尝试重新创建连接后重试一次
            if (isConnectionError(e)) {
                log.info("Connection error detected, recreating ChatClient");
                try {
                    this.currentChatClient = ChatClient.builder(chatModel).build();
                    StringBuilder retryBuilder = new StringBuilder();
                    currentChatClient.prompt(prompt)
                            .user(question)
                            .stream()
                            .content()
                            .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)))
                            .doOnNext(chunk -> {
                                // 不要过滤掉空白字符！
                                if (chunk == null || chunk.isEmpty()) {
                                    return;
                                }
                                retryBuilder.append(chunk);
                            })
                            .blockLast();
                    return retryBuilder.toString();
                } catch (Exception retryE) {
                    log.error("Retry after connection recreation failed", retryE);
                    throw retryE;
                }
            }
            throw e;
        }
    }

    public String askStream(String prompt, String question, Consumer<String> chunkConsumer) {
        // 在请求前验证连接
        // ensureConnectionValid();
        this.currentChatClient = ChatClient.builder(chatModel).build();

        StringBuilder contentBuilder = new StringBuilder();
        try {
            currentChatClient.prompt(prompt)
                    .user(question)
                    .stream()
                    .content()
                    .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)))
                    .retryWhen(buildRetrySpec())
                    .doOnNext(chunk -> {
                        // 不要过滤掉空白字符！空格、换行等都是有意义的
                        // 只过滤完全空的 chunk
                        if (chunk == null || chunk.isEmpty()) {
                            return;
                        }

                        log.info("LlmService.askStream chunk #{}: [{}] (length={})",
                            contentBuilder.length() + chunk.length(), chunk, chunk.length());
                        contentBuilder.append(chunk);
                        if (chunkConsumer != null) {
                            chunkConsumer.accept(chunk);
                        }
                    })
                    .blockLast();

            String result = contentBuilder.toString();
            log.info("LlmService.askStream completed. Total length: {}", result.length());
            return result;
        } catch (Exception e) {
            log.error("askStream() failed, attempting to recreate connection", e);
            // 如果出现连接相关错误，尝试重新创建连接后重试一次
            if (isConnectionError(e)) {
                log.info("Connection error detected, recreating ChatClient");
                try {
                    this.currentChatClient = ChatClient.builder(chatModel).build();
                    StringBuilder retryBuilder = new StringBuilder();
                    currentChatClient.prompt(prompt)
                            .user(question)
                            .stream()
                            .content()
                            .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)))
                            .doOnNext(chunk -> {
                                // 不要过滤掉空白字符！
                                if (chunk == null || chunk.isEmpty()) {
                                    return;
                                }
                                log.info("LlmService.askStream retry chunk: [{}]", chunk);
                                retryBuilder.append(chunk);
                                if (chunkConsumer != null) {
                                    chunkConsumer.accept(chunk);
                                }
                            })
                            .blockLast();
                    return retryBuilder.toString();
                } catch (Exception retryE) {
                    log.error("Retry after connection recreation failed", retryE);
                    throw retryE;
                }
            }
            throw e;
        }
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

    /**
     * 判断是否为连接相关的错误
     */
    private boolean isConnectionError(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        String msg = throwable.getMessage();
        if (StrUtil.isBlank(msg)) {
            return false;
        }
        String lower = msg.toLowerCase();
        return lower.contains("connection reset")
                || lower.contains("connection refused")
                || lower.contains("connection closed")
                || lower.contains("connection timeout")
                || lower.contains("broken pipe")
                || lower.contains("econnreset")
                || lower.contains("econnrefused");
    }

    /**
     * 手动重新创建连接（可通过管理端点调用）
     */
    public void refreshConnection() {
        log.info("Manual connection refresh requested");
        try {
            this.currentChatClient = ChatClient.builder(chatModel).build();
            this.lastRequestTime.set(System.currentTimeMillis());
            log.info("ChatClient refreshed successfully");
        } catch (Exception e) {
            log.error("Failed to refresh ChatClient", e);
        }
    }

    /**
     * 获取连接状态信息（用于监控）
     */
    public String getConnectionStatus() {
        long idleTime = System.currentTimeMillis() - lastRequestTime.get();
        return String.format("Idle time: %dms, Max idle: %dms, Status: %s",
                idleTime, connectionMaxIdleMs,
                idleTime > connectionMaxIdleMs ? "STALE" : "ACTIVE");
    }
}