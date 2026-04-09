package com.cmict.agent.node.queryData;


import com.cmict.agent.entity.MetadataSkill;
import com.cmict.agent.entity.QueryState;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.agent.service.LlmService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class SqlReviewNode {

    private final LlmService llmService;

    @Resource
    private SysPromptMapper sysPromptMapper;

    public QueryState execute(QueryState state) {

        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_sql_critic");

        String prompt = sysPrompt.getPromptContent();
        prompt = prompt + "    备注： 数据库类型为 " + state.getDbType();

        StringBuilder selectSkillContent = new StringBuilder();
        for (MetadataSkill skill : state.getSelectedSkills()) {
            selectSkillContent.append(skill.getSkillContent()).append(";       ");
        }
        String input =
                "库表相关信息:  " + selectSkillContent  +
                "用户问题:" + state.getRewrittenQuestion()  +
                "sql:   " +  state.getSql()
        ;

        String review = llmService.ask(prompt, input);

        if (review.contains("pass")) {
            state.setSqlPass(true);
        } else {
            state.setSqlPass(false);
            state.setSqlReviewComment(review);
            state.setRetryCount(state.getRetryCount() + 1);
        }

        return state;
    }
}
