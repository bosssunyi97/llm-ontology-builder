package com.cmict.agent.node.queryData;

import com.cmict.agent.entity.QueryState;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.agent.service.LlmService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RewriteQuestionNode {

    private final LlmService llmService;

    @Resource
    private SysPromptMapper sysPromptMapper;

    public QueryState execute(QueryState state) {
        // 查询sql改写 提示词
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_question_rewrite");
        String prompt = sysPrompt.getPromptContent();
        String result = llmService.ask(prompt, state.getQuestion());
        state.setRewrittenQuestion(result);
        return state;
    }
}
