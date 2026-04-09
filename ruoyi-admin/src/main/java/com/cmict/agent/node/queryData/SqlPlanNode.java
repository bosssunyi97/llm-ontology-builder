package com.cmict.agent.node.queryData;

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
public class SqlPlanNode {

    private static final String NODE_CODE = "sql_plan";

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
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_sql_planning");

        String prompt = sysPrompt.getPromptContent();
        prompt = prompt + "    备注： 数据库类型为 " + state.getDbType();

        StringBuilder selectSkillContent = new StringBuilder();
        for (MetadataSkill skill : state.getSelectedSkills()) {
            selectSkillContent.append(skill.getSkillContent()).append(";       ");
        }

        String input =
                "库表相关信息：" + selectSkillContent +
                        "用户问题：" + state.getRewrittenQuestion();

        String plan;
        if (eventConsumer == null) {
            plan = llmService.ask(prompt, input);
        } else {
            plan = llmService.askStream(prompt, input, chunk -> emitChunk(eventConsumer, chunk));
        }

        state.setSqlPlan(plan);

        return state;
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}
