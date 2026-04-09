package com.cmict.agent.node.queryData;

import com.cmict.agent.entity.QueryState;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.agent.service.LlmService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

@Component
@RequiredArgsConstructor
public class RewriteQuestionNode {

    private static final String NODE_CODE = "rewrite";

    private final LlmService llmService;

    @Resource
    private SysPromptMapper sysPromptMapper;

    public QueryState execute(QueryState state) {
        return executeInternal(state, null);
    }

    public QueryState executeStream(QueryState state, BiConsumer<String, Object> eventConsumer) {
        return executeInternal(state, eventConsumer);
    }

    private QueryState executeInternal(QueryState state, BiConsumer<String, Object> eventConsumer) {
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_question_rewrite");
        String prompt = sysPrompt.getPromptContent();

        String result;
        if (eventConsumer == null) {
            result = llmService.ask(prompt, state.getQuestion());
        } else {
            result = llmService.askStream(prompt, state.getQuestion(), chunk -> emitChunk(eventConsumer, chunk));
        }

        state.setRewrittenQuestion(result);
        return state;
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}
