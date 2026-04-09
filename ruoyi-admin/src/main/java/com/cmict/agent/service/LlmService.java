package com.cmict.agent.service;

import cn.hutool.core.util.StrUtil;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
public class LlmService {

    @Resource
    private ChatClient chatClient;


    public String ask(String prompt, String question) {
        return this.chatClient.prompt(prompt).user(question).call()
                .content();
    }

    public String askStream(String prompt, String question, Consumer<String> chunkConsumer) {
        StringBuilder contentBuilder = new StringBuilder();
        this.chatClient.prompt(prompt)
                .user(question)
                .stream()
                .content()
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
}