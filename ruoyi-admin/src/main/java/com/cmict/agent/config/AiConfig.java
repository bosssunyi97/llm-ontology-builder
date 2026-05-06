package com.cmict.agent.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 配置类
 * 支持动态连接管理和重连机制
 */
@Slf4j
@Configuration
public class AiConfig {

    /**
     * 创建 ChatClient Bean
     * 注意：这个 Bean 的生命周期由 LlmService 管理
     * LlmService 会在连接空闲过久或出现错误时重新创建
     */
    @Bean
    public ChatClient chatClient(ChatModel chatModel) {
        log.info("Creating ChatClient with ChatModel: {}", chatModel.getClass().getSimpleName());
        return ChatClient.builder(chatModel).build();
    }
}
