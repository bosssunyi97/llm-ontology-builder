package com.cmict.agent.node.queryData;

import cn.hutool.core.util.ObjectUtil;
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
public class SqlGenerateNode {

    private static final String NODE_CODE = "sql_generate";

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
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("angent_querydata_sql_generation");

        String prompt = sysPrompt.getPromptContent().replace("{dbType}", state.getDbType());

        StringBuilder selectSkillContent = new StringBuilder();
        for (MetadataSkill skill : state.getSelectedSkills()) {
            selectSkillContent.append(skill.getSkillContent()).append(";       ");
        }
        String input =
                "库表相关信息：" + selectSkillContent +
                        "用户问题：" + state.getRewrittenQuestion() +
                        "SQL生成规划" + state.getSqlPlan();

        if (ObjectUtil.isNotEmpty(state.getSql()) && ObjectUtil.isNotEmpty(state.getSqlReviewComment())) {
            input += " 上一轮sql：" + state.getSql() + "\n" + state.getSqlReviewComment();
            input += " 上一轮sql审查建议：" + state.getSqlReviewComment() + "\n" + state.getSqlReviewComment();
        }

        String sql;
        if (eventConsumer == null) {
            sql = llmService.ask(prompt, input);
        } else {
            sql = llmService.askStream(prompt, input, chunk -> emitChunk(eventConsumer, chunk));
        }

        sql = sql.replace("```sql", "");
        sql = sql.replace("`", "");

        state.setSql(sql);

        return state;
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}
