package com.cmict.agent.node.queryData;

import com.cmict.agent.entity.QueryState;
import com.cmict.dbapi.service.ISqlExecutingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

@Component
@RequiredArgsConstructor
@Slf4j
public class SqlExecuteNode {

    private static final Log log = LogFactory.getLog(SqlExecuteNode.class);
    @Autowired
    private ISqlExecutingService iSqlExecutingService;


    public QueryState execute(QueryState state) {
        log.info("开始执行ai生成的sql： {}" + state.getSql());
        List<Map<String, Object>> result = iSqlExecutingService.queryList(state.getDsId(), state.getSql(), new HashMap(), false);
        state.setSqlResult(result);
        return state;
    }

    public QueryState executeStream(QueryState state, BiConsumer<String, Object> eventConsumer) {
        return execute(state);
    }
}
