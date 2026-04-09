package com.cmict.agent.node.queryData;

import com.cmict.agent.entity.QueryState;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


/**
 * LangGraph4j 真正组图
 * */
@Component
@RequiredArgsConstructor
public class QueryDataGraphBuilder {

    @Resource
    private RewriteQuestionNode rewriteNode;

    public QueryState run(String question) {
        // 第一步 sql改写
        QueryState state = new QueryState();
        state.setQuestion(question);

        state = rewriteNode.execute(state);
        return state;
    }
}
