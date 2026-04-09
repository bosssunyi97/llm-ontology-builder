package com.cmict.agent.node.queryData;

import cn.hutool.json.JSONUtil;
import com.cmict.agent.entity.QueryState;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.agent.service.LlmService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AnswerSummaryNode {

    private final LlmService llmService;

    @Resource
    private SysPromptMapper sysPromptMapper;

    public QueryState execute(QueryState state) {

        // 获取提示词
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_result_explanation");


        String input =
                "用户问题：" + state.getRewrittenQuestion() +
                "从数据库查询结果" + JSONUtil.toJsonStr(state.getSqlResult());
        // 用户问题 + sql结果
        String answer = llmService.ask(sysPrompt.getPromptContent(), input);

        state.setFinalAnswer(answer);

        return state;
    }
}
