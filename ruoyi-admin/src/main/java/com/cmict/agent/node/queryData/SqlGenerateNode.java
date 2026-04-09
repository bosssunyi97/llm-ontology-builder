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

@Component
@RequiredArgsConstructor
public class SqlGenerateNode {
    private final LlmService llmService;

    @Resource
    private SysPromptMapper sysPromptMapper;

    public QueryState execute(QueryState state) {

        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("angent_querydata_sql_generation");

        String prompt = sysPrompt.getPromptContent().replace("{dbType}", state.getDbType());

        StringBuilder selectSkillContent = new StringBuilder();
        for (MetadataSkill skill : state.getSelectedSkills()) {
            selectSkillContent.append(skill.getSkillContent()).append(";       ");
        }
        String input =
                "库表相关信息：" + selectSkillContent  +
                "用户问题：" + state.getRewrittenQuestion()  +
                "SQL生成规划" + state.getSqlPlan()
        ;

        String sql = llmService.ask(prompt, input);

        sql = sql.replace("```sql", "");
        sql = sql.replace("`", "");

        state.setSql(sql);

        return state;
    }
}
