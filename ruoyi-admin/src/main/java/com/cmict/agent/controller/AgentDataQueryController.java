package com.cmict.agent.controller;


import com.cmict.agent.entity.QueryState;
import com.cmict.agent.node.queryData.QueryDataGraphBuilder;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.core.model.HttpResult;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;


/**
 * @Description: 智能问数核心逻辑
 * @Author: sunyi
 * @Date: 2026/4/9
 * */
@RestController
@RequestMapping("/ai/ask")
public class AgentDataQueryController {

    @Resource
    private QueryDataGraphBuilder queryDataGraphBuilder;
    @Resource
    private IDataSourceService dataSourceService;


    @Operation(summary = "智能问数api")
    @PostMapping(value = "/data/string")
    public QueryState extractMetadataStream(@Valid @RequestBody AiAskDataReq req) {
        DataSource dataSource = dataSourceService.getById(req.getDsId());

        return queryDataGraphBuilder.run(req.getQuery());
    }

    @Data
    public static class AiAskDataReq {
        @NotBlank(message = "数据源ID不能为空")
        private String dsId;

        @NotBlank(message = "用户问题不能为空")
        private String query;
    }
}
