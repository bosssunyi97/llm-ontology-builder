package com.cmict.agent.service;

import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LlmService {

    @Resource
    private ChatClient chatClient;


    public String ask(String prompt, String question) {
        return this.chatClient.prompt(prompt).user(question).call()
                .content();
    }
}