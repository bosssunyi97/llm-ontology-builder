package com.cmict.agent.node.queryData;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.agent.entity.MetadataSkill;
import com.cmict.agent.entity.QueryState;
import com.cmict.dbapi.entity.DataSource;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;


/**
 * LangGraph4j 真正组图
 * */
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

        QueryState state = new QueryState();
        state.setQuestion(question);
        state.setDsId(dataSource.getId());
        state.setDsName(dataSource.getDsName());
        state.setDbType(dataSource.getDbType());

        state = rewriteNode.execute(state);
        state = skillSelectNode.execute(state);
        state = sqlPlanNode.execute(state);
        do {
            state = sqlGenerateNode.execute(state);
            state = sqlReviewNode.execute(state);

        } while (!state.getSqlPass() && state.getRetryCount() < 3);

        state = sqlExecuteNode.execute(state);
        state = answerSummaryNode.execute(state);

        return state;
    }
}
