package com.cmict.agent.node.queryData;

import com.cmict.agent.entity.QueryState;
import com.cmict.dbapi.entity.DataSource;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;


/**
 * LangGraph4j 真正组图
 */
@Component
@RequiredArgsConstructor
public class QueryDataGraphBuilder {

    @Resource
    private RewriteQuestionNode rewriteNode;
    @Resource
    private SkillSelectNode skillSelectNode;
    @Resource
    private SqlPlanNode sqlPlanNode;
    @Resource
    private SqlGenerateNode sqlGenerateNode;
    @Resource
    private SqlReviewNode sqlReviewNode;
    @Resource
    private SqlExecuteNode sqlExecuteNode;
    @Resource
    private AnswerSummaryNode answerSummaryNode;

    public QueryState run(String question, DataSource dataSource) {
        QueryState state = initState(question, dataSource);

        state = rewriteNode.execute(state);
        state = skillSelectNode.execute(state);
        state = sqlPlanNode.execute(state);
        do {
            state = sqlGenerateNode.execute(state);
            state = sqlReviewNode.execute(state);

        } while (!Boolean.TRUE.equals(state.getSqlPass()) && state.getRetryCount() < 3);

        state = sqlExecuteNode.execute(state);
        state = answerSummaryNode.execute(state);

        return state;
    }

    public QueryState runStream(String question, DataSource dataSource, BiConsumer<String, Object> eventConsumer) {
        QueryState state = initState(question, dataSource);
        emitStep(eventConsumer, "init", "start", "开始执行智能问数流程");

        emitStep(eventConsumer, "rewrite", "start", "开始问题改写");
        state = rewriteNode.executeStream(state, eventConsumer);
        emitStep(eventConsumer, "rewrite", "end", "问题改写完成");

        emitStep(eventConsumer, "skill_select", "start", "开始选择可用技能");
        state = skillSelectNode.executeStream(state, eventConsumer);
        emitStep(eventConsumer, "skill_select", "end", "技能选择完成，命中 " + (state.getSelectedSkills() == null ? 0 : state.getSelectedSkills().size()) + " 个");

        emitStep(eventConsumer, "sql_plan", "start", "开始SQL规划");
        state = sqlPlanNode.executeStream(state, eventConsumer);
        emitStep(eventConsumer, "sql_plan", "end", "SQL规划完成");

        int round = 0;
        do {
            round++;
            emitStep(eventConsumer, "sql_generate", "start", "开始SQL生成，第 " + round + " 轮");
            state = sqlGenerateNode.executeStream(state, eventConsumer);
            emitStep(eventConsumer, "sql_generate", "end", "SQL生成完成");

            emitStep(eventConsumer, "sql_review", "start", "开始SQL审查");
            state = sqlReviewNode.executeStream(state, eventConsumer);
            emitStep(eventConsumer, "sql_review", "end", Boolean.TRUE.equals(state.getSqlPass())
                    ? "SQL审查通过"
                    : "SQL审查未通过，准备重试");
        } while (!Boolean.TRUE.equals(state.getSqlPass()) && state.getRetryCount() < 3);

        emitStep(eventConsumer, "sql_execute", "start", "开始执行SQL");
        state = sqlExecuteNode.executeStream(state, eventConsumer);
        emitStep(eventConsumer, "sql_execute", "end", "SQL执行完成，返回 " + (state.getSqlResult() == null ? 0 : state.getSqlResult().size()) + " 行");

        emitStep(eventConsumer, "answer_summary", "start", "开始生成最终答案");
        state = answerSummaryNode.executeStream(state, eventConsumer);
        emitStep(eventConsumer, "answer_summary", "end", "最终答案生成完成");

        emitStep(eventConsumer, "finish", "end", "流程执行完成");
        return state;
    }

    private QueryState initState(String question, DataSource dataSource) {
        QueryState state = new QueryState();
        state.setQuestion(question);
        state.setDsId(dataSource.getId());
        state.setDsName(dataSource.getDsName());
        state.setDbType(dataSource.getDbType());
        return state;
    }

    private void emitStep(BiConsumer<String, Object> eventConsumer, String node, String status, String message) {
        if (eventConsumer == null) {
            return;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", node);
        payload.put("status", status);
        payload.put("message", message);
        eventConsumer.accept("step", payload);
    }
}
