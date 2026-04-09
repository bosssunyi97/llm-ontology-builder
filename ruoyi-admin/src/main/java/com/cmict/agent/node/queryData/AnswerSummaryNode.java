package com.cmict.agent.node.queryData;

import cn.hutool.json.JSONUtil;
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
public class AnswerSummaryNode {

    private static final String NODE_CODE = "answer_summary";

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
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_result_explanation");

        String input =
                "用户问题：" + state.getRewrittenQuestion() +
                        "从数据库查询结果" + JSONUtil.toJsonStr(state.getSqlResult());

        String answer;
        if (eventConsumer == null) {
            answer = llmService.ask(sysPrompt.getPromptContent(), input);
        } else {
            answer = llmService.askStream(sysPrompt.getPromptContent(), input, chunk -> emitChunk(eventConsumer, chunk));
        }

        state.setFinalAnswer(answer);

        return state;
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}
