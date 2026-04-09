package com.cmict.agent.node.queryData;


import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.agent.entity.MetadataSkill;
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
public class SqlReviewNode {

    private static final String NODE_CODE = "sql_review";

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
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_sql_critic");

        String prompt = sysPrompt.getPromptContent();
        prompt = prompt + "    备注： 数据库类型为 " + state.getDbType();

        StringBuilder selectSkillContent = new StringBuilder();
        for (MetadataSkill skill : state.getSelectedSkills()) {
            selectSkillContent.append(skill.getSkillContent()).append(";       ");
        }
        String input =
                "库表相关信息:  " + selectSkillContent +
                        "用户问题:" + state.getRewrittenQuestion() +
                        "sql:   " + state.getSql();

        String review;
        if (eventConsumer == null) {
            review = llmService.ask(prompt, input);
        } else {
            review = llmService.askStream(prompt, input, chunk -> emitChunk(eventConsumer, chunk));
        }

        // 兜底 防止大模型返回多余字符串
        review = review.replace("```json", "").replace("```", "");
        if (review.contains("pass")) {
            JSONObject jsonObject = JSONUtil.parseObj(review);
            if (jsonObject.containsKey("pass") && ObjectUtil.equals(jsonObject.get("pass"), "true")) {
                state.setSqlPass(true);
                state.setSqlReviewComment(null);
            } else {
                state.setSqlPass(false);
                state.setSqlReviewComment(review);
                state.setRetryCount(state.getRetryCount() + 1);
            }
        } else {
            state.setSqlPass(false);
            state.setSqlReviewComment(review);
            state.setRetryCount(state.getRetryCount() + 1);
        }

        return state;
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}
