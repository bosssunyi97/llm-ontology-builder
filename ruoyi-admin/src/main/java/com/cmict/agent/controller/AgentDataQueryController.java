package com.cmict.agent.controller;


import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.agent.entity.MetadataSkill;
import com.cmict.agent.entity.QueryState;
import com.cmict.agent.node.queryData.QueryDataGraphBuilder;
import com.cmict.agent.service.IMetadataSkillService;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.exception.ParamErrorException;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;


/**
 * @Description: 智能问数核心逻辑
 * @Author: sunyi
 * @Date: 2026/4/9
 */
@Slf4j
@RestController
@RequestMapping("/ai/ask")
public class AgentDataQueryController {

    @Resource
    private QueryDataGraphBuilder queryDataGraphBuilder;
    @Resource
    private IDataSourceService dataSourceService;
    @Resource
    private IMetadataSkillService metadataSkillService;
    @Resource(name = "agentAsyncExecutor")
    private Executor agentAsyncExecutor;


    @Operation(summary = "智能问数api")
    @PostMapping(value = "/data/string")
    public QueryState extractMetadataStream(@Valid @RequestBody AiAskDataReq req) {
        DataSource dataSource = validateDataSourceAndSkills(req);
        return queryDataGraphBuilder.run(req.getQuery(), dataSource);
    }

    @Operation(summary = "智能问数api（流式）")
    @PostMapping(value = "/data/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter askDataStream(@Valid @RequestBody AiAskDataReq req) {
        // 改为 5 分钟超时，而不是 0
        SseEmitter emitter = new SseEmitter(300000L);

        CompletableFuture.runAsync(() -> {
            try {
                DataSource dataSource = validateDataSourceAndSkills(req);
                QueryState finalState = queryDataGraphBuilder.runStream(req.getQuery(), dataSource,
                        (eventName, payload) -> sendEventQuietly(emitter, eventName, payload));

                sendEventQuietly(emitter, "result", finalState);
                sendEventQuietly(emitter, "done", "已完成");
                emitter.complete();
            } catch (Exception e) {
                log.error("Stream processing failed", e);
                Map<String, Object> error = new LinkedHashMap<>();
                error.put("message", e.getMessage());
                sendEventQuietly(emitter, "error", error);
                emitter.complete();
            }
        }, agentAsyncExecutor);

        return emitter;
    }

    private DataSource validateDataSourceAndSkills(AiAskDataReq req) {
        DataSource dataSource = dataSourceService.getById(req.getDsId());
        if (ObjectUtil.isEmpty(dataSource)) {
            throw new ParamErrorException("请正确选择数据源");
        }
        if (ObjectUtil.isEmpty(dataSource.getDbType())) {
            throw new ParamErrorException("请为该数据源正确选择数据库类型，以便正确生成mysql");
        }

        LambdaQueryWrapper<MetadataSkill> metadataSkillLambdaQueryWrapper = new LambdaQueryWrapper<>();
        metadataSkillLambdaQueryWrapper.eq(MetadataSkill::getDsId, req.getDsId());
        List<MetadataSkill> skills = metadataSkillService.list(metadataSkillLambdaQueryWrapper);
        if (ObjectUtil.isEmpty(skills)) {
            throw new ParamErrorException("未从本数据源中检索到任何skills，请先从数据源管理中进行 AI 分析");
        }
        return dataSource;
    }

    private void sendEventQuietly(SseEmitter emitter, String eventName, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(payload));
        } catch (IOException e) {
            // 添加日志而不是完全忽略异常
            log.warn("Failed to send SSE event: eventName={}, error={}", eventName, e.getMessage());
        }
    }

    @Data
    public static class AiAskDataReq {
        @NotBlank(message = "数据源ID不能为空")
        private String dsId;

        @NotBlank(message = "用户问题不能为空")
        private String query;
    }
}
