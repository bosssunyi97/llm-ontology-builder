package com.cmict.agent.node.queryData;

import cn.hutool.core.util.ObjectUtil;
import com.cmict.agent.entity.MetadataSkill;
import com.cmict.agent.entity.QueryState;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.agent.service.LlmService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

@Slf4j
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

        log.info("===== SqlGenerateNode.executeInternal =====");
        log.info("Raw SQL from LLM: [{}]", sql);
        log.info("Raw SQL length: {}", sql.length());
        log.info("Raw SQL bytes: {}", sql.getBytes(java.nio.charset.StandardCharsets.UTF_8).length);

        sql = cleanSql(sql);

        log.info("Cleaned SQL: [{}]", sql);
        log.info("Cleaned SQL length: {}", sql.length());
        log.info("==========================================");

        state.setSql(sql);

        return state;
    }

    /**
     * 清理 SQL - 移除代码块标记和规范化空格
     */
    private String cleanSql(String sql) {
        if (ObjectUtil.isEmpty(sql)) {
            return sql;
        }

        // 移除 markdown 代码块标记（带或不带空格）
        sql = sql.replaceAll("```sql\\s*", "");
        sql = sql.replaceAll("```\\s*", "");
        sql = sql.replaceAll("`", "");

        // 移除前后空格和换行
        sql = sql.trim();

        // 规范化空格：多个连续空格/制表符/换行 → 单个空格
        sql = sql.replaceAll("\\t", " ");  // 制表符 → 空格
        sql = sql.replaceAll(" +", " ");    // 多个空格 → 单个空格

        // 修复 LLM 常见的空格遗漏问题
        // sql = fixCommonSqlSpaceIssues(sql);

        return sql;
    }

    /**
     * 修复 LLM 常见的 SQL 空格问题
     * 例如: INTERVAL10 DAY → INTERVAL 10 DAY
     */
    private String fixCommonSqlSpaceIssues(String sql) {
        // 1. 函数和参数之间的空格问题
        // INTERVAL 后面必须有空格（INTERVAL10 → INTERVAL 10）
        sql = sql.replaceAll("(?i)INTERVAL(\\d)", "INTERVAL $1");
        sql = sql.replaceAll("(?i)INTERVAL\\s*\\(", "INTERVAL (");

        // LIMIT 后面必须有空格（LIMIT10 → LIMIT 10）
        sql = sql.replaceAll("(?i)LIMIT(\\d)", "LIMIT $1");

        // OFFSET 后面必须有空格（OFFSET10 → OFFSET 10）
        sql = sql.replaceAll("(?i)OFFSET(\\d)", "OFFSET $1");

        // DATE_SUB, DATE_ADD 等日期函数
        sql = sql.replaceAll("(?i)DATE_SUB\\s*\\(", "DATE_SUB(");
        sql = sql.replaceAll("(?i)DATE_ADD\\s*\\(", "DATE_ADD(");
        sql = sql.replaceAll("(?i)CURDATE\\s*\\(", "CURDATE(");

        // 2. SQL 关键字后面必须有空格
        // FROM 后面必须有空格（FROM表 → FROM 表）
        sql = sql.replaceAll("(?i)\\bFROM([A-Za-z_`])", "FROM $1");
        sql = sql.replaceAll("(?i)\\bWHERE([A-Za-z_`])", "WHERE $1");
        sql = sql.replaceAll("(?i)\\bAND([A-Za-z_`])", "AND $1");
        sql = sql.replaceAll("(?i)\\bOR([A-Za-z_`])", "OR $1");
        sql = sql.replaceAll("(?i)\\bJOIN([A-Za-z_`])", "JOIN $1");
        sql = sql.replaceAll("(?i)\\bINNER\\s+JOIN([A-Za-z_`])", "INNER JOIN $1");
        sql = sql.replaceAll("(?i)\\bLEFT\\s+JOIN([A-Za-z_`])", "LEFT JOIN $1");
        sql = sql.replaceAll("(?i)\\bRIGHT\\s+JOIN([A-Za-z_`])", "RIGHT JOIN $1");
        sql = sql.replaceAll("(?i)\\bON([A-Za-z_`=])", "ON $1");
        sql = sql.replaceAll("(?i)\\bAS([A-Za-z_`])", "AS $1");
        sql = sql.replaceAll("(?i)\\bBETWEEN([0-9])", "BETWEEN $1");
        sql = sql.replaceAll("(?i)\\bIN\\s*\\(", "IN (");
        sql = sql.replaceAll("(?i)\\bNOT\\s+IN\\s*\\(", "NOT IN (");
        sql = sql.replaceAll("(?i)\\bGROUP\\s+BY([A-Za-z_`])", "GROUP BY $1");
        sql = sql.replaceAll("(?i)\\bORDER\\s+BY([A-Za-z_`])", "ORDER BY $1");
        sql = sql.replaceAll("(?i)\\bHAVING([A-Za-z_`])", "HAVING $1");
        sql = sql.replaceAll("(?i)\\bUNION([A-Za-z_`])", "UNION $1");
        sql = sql.replaceAll("(?i)\\bDESC([^a-zA-Z_`])", "DESC$1");  // DESC 后面可能是逗号或空格
        sql = sql.replaceAll("(?i)\\bASC([^a-zA-Z_`])", "ASC$1");    // ASC 后面可能是逗号或空格

        // 3. 操作符空格问题（=1 → = 1, >=1 → >= 1）
        // 但要避免重复添加空格
        sql = sql.replaceAll("([<>=!]+)([0-9'\"a-zA-Z_`])", "$1 $2");

        // 4. 逗号后面的空格（field1,field2 → field1, field2）
        sql = sql.replaceAll(",([^ ])", ", $1");

        // 5. 括号内部的空格规范
        // 函数调用后不应该有空格：CURDATE () → CURDATE()
        sql = sql.replaceAll("(?i)\\)\\s*,", "),");
        sql = sql.replaceAll("(?i)\\(\\s+", "(");
        sql = sql.replaceAll("(?i)\\s+\\)", ")");

        // 6. 多个连续空格再次规范化
        sql = sql.replaceAll(" +", " ");

        return sql;
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        if (ObjectUtil.isNotEmpty(chunk)) {
            log.debug("SqlGenerateNode emitChunk: [{}] (length={})", chunk, chunk.length());
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}
