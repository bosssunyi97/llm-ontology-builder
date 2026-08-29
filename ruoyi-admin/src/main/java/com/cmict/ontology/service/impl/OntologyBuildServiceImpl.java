package com.cmict.ontology.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.ontology.graph.OntologyGraphFactory;
import com.cmict.ontology.graph.OntologyState;
import com.cmict.ontology.graph.StepEmitter;
import com.cmict.ontology.model.OntologyTableRef;
import com.cmict.ontology.model.dto.OntologyAnalyzeDTO;
import com.cmict.ontology.model.dto.OntologyGenerateDTO;
import com.cmict.ontology.model.vo.OntologyChatSessionVO;
import com.cmict.ontology.model.vo.OntologyExistsVO;
import com.cmict.ontology.model.vo.SchemaReadyVO;
import com.cmict.ontology.service.IOntologyBuildService;
import com.cmict.ontology.service.IOntologyChatTraceService;
import com.cmict.ontology.service.IOntologyMaterialService;
import com.cmict.ontology.service.IOntologyService;
import com.cmict.ontology.service.OntologySupplementBriefService;
import com.cmict.ontology.service.OntologyTableProfileService;
import com.cmict.ontology.service.SchemaContextService;
import com.cmict.ontology.support.OntologyTableRefs;
import com.cmict.dbapi.model.vo.DataSourcePreviewVO;
import com.cmict.ontology.util.OntologyLlmStreamUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Service
@RequiredArgsConstructor
public class OntologyBuildServiceImpl implements IOntologyBuildService {

    /** 生成本体含多轮 LLM，需远长于默认 10 分钟 */
    private static final long SSE_TIMEOUT_MS = 3_600_000L;
    /** 流式 delta 落库节流，避免每个 token 一次事务拖死 SSE */
    private static final long STEP_PERSIST_INTERVAL_MS = 5_000L;

    private final SchemaContextService schemaContextService;
    private final OntologyChatClientFactory chatClientFactory;
    private final OntologyGraphFactory graphFactory;
    private final IOntologyService ontologyService;
    private final IDataSourceService dataSourceService;
    private final IOntologyChatTraceService chatTraceService;
    private final IOntologyMaterialService ontologyMaterialService;
    private final OntologySupplementBriefService supplementBriefService;
    private final OntologyTableProfileService tableProfileService;
    private final com.cmict.dbapi.service.IDataSourceObjectService dataSourceObjectService;

    @Autowired
    @Qualifier("taskProgressExecutor")
    private Executor taskProgressExecutor;

    @Override
    public SchemaReadyVO checkSchemaReady(String dsId) {
        validateDsExists(dsId);
        int tableCount = schemaContextService.countTables(dsId);
        if (tableCount <= 0) {
            return new SchemaReadyVO(false, 0, "尚未完成数据源 Schema 抽取，请先扫描数据源");
        }
        return new SchemaReadyVO(true, tableCount, "Schema 已就绪，共 " + tableCount + " 张表");
    }

    @Override
    public OntologyChatSessionVO getSession(String dsId) {
        validateDsExists(dsId);
        OntologyChatSessionVO vo = chatTraceService.getSession(dsId);
        if (vo == null) {
            vo = new OntologyChatSessionVO();
            vo.setDsId(dsId);
        }
        vo.setMaterials(ontologyMaterialService.list(dsId));
        return vo;
    }

    @Override
    public DataSourcePreviewVO scannedInventory(String dsId) {
        validateDsExists(dsId);
        return dataSourceObjectService.inventoryScanned(dsId);
    }

    @Override
    public SseEmitter analyzeStream(OntologyAnalyzeDTO dto) {
        validateDsExists(dto.getDsId());
        if (dto.getModelId() == null) {
            throw new ParamErrorException("请选择模型");
        }
        SchemaReadyVO ready = checkSchemaReady(dto.getDsId());
        if (!ready.isReady()) {
            throw new ParamErrorException(ready.getMessage());
        }

        var scope = resolveScope(dto.getDsId(), dto.getTables());
        if (scope.isEmpty()) {
            throw new ParamErrorException("请至少选择一张表进行分析");
        }
        chatTraceService.saveSelectedTables(dto.getDsId(), dto.getModelId(), OntologyTableRefs.toJson(scope));
        String schemaText = schemaContextService.buildSchemaSummaryText(dto.getDsId(), scope);
        String systemPrompt = graphFactory.getSchemaAnalyzePrompt();
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        taskProgressExecutor.execute(() -> runAnalyze(dto, scope, schemaText, systemPrompt, emitter));
        return emitter;
    }

    private void runAnalyze(OntologyAnalyzeDTO dto, java.util.List<OntologyTableRef> scope,
                            String schemaText, String systemPrompt, SseEmitter emitter) {
        AtomicBoolean completed = new AtomicBoolean(false);
        try {
            chatTraceService.ensureSession(dto.getDsId(), dto.getModelId());
            String brief = supplementBriefService.ensureBrief(dto.getDsId(), dto.getModelId(), dto.getUserNote(), scope);
            String profile = tableProfileService.profileForAnalyze(dto.getDsId(), scope);
            String schemaWithProfile = schemaText;
            if (StrUtil.isNotBlank(profile)) {
                schemaWithProfile = schemaText + "\n" + profile;
            }
            log.info("开始 Schema 分析流式调用, dsId={}, schemaChars={}, briefChars={}", dto.getDsId(),
                    schemaWithProfile == null ? 0 : schemaWithProfile.length(),
                    brief == null ? 0 : brief.length());

            // 分析：思考 + 回答分离；低 effort + 高 max_tokens，避免 CoT 吃光输出额度
            OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                    dto.getModelId(),
                    OntologyLlmStreamUtil.StreamOptions.builder()
                            .disableThinking(false)
                            .reasoningEffort("low")
                            .requestTimeoutSeconds(900)
                            .build(),
                    systemPrompt,
                    "请分析以下数据库 Schema，用中文输出业务域划分、核心对象与潜在关系的摘要，便于用户确认是否开始生成本体。"
                            + "可结合【补充简报】中的口径、枚举与同义词；表和字段以下方 Schema 为准，不要编造材料里没有的表。"
                            + "样例行与 inferredEnum 用于判断状态/类型等枚举字段；用户已补充的 enum 优先，未补充的用库中去重码值。"
                            + "先在内部简要思考，最终回答请用 Markdown 结构化输出，不要把最终摘要只写在思考里。\n\n"
                            + buildAnalyzeUserExtra(dto.getUserNote(), brief)
                            + schemaWithProfile,
                    new OntologyLlmStreamUtil.TokenSink() {
                        @Override
                        public void onThinking(String delta) {
                            sendAnalyzeEvent(emitter, "thinking", delta);
                        }

                        @Override
                        public void onContent(String delta) {
                            sendAnalyzeEvent(emitter, "content", delta);
                        }
                    }
            );

            chatTraceService.saveAnalyzeResult(dto.getDsId(), dto.getModelId(),
                    streamed.getThinking(), streamed.getContent());

            Map<String, Object> done = new java.util.LinkedHashMap<>();
            done.put("type", "done");
            done.put("dsId", dto.getDsId());
            done.put("thinking", streamed.getThinking());
            done.put("content", streamed.getContent());
            done.put("length", streamed.getContent().length());
            done.put("promotedFromThinking", streamed.isPromotedFromThinking());
            done.put("finishReason", StrUtil.blankToDefault(streamed.getFinishReason(), ""));
            if (streamed.isPromotedFromThinking()) {
                done.put("warning", "模型思考占用了输出额度，已将思考内容作为回答展示；建议在模型配置中提高 max_tokens");
            }
            emitter.send(SseEmitter.event().data(JSONUtil.toJsonStr(done)));
            completed.set(true);
            emitter.complete();
        } catch (Exception e) {
            log.error("Schema 分析失败, dsId={}", dto.getDsId(), e);
            try {
                emitter.send(SseEmitter.event().data(JSONUtil.toJsonStr(Map.of(
                        "type", "error",
                        "message", StrUtil.blankToDefault(e.getMessage(), "分析失败")
                ))));
            } catch (Exception ignored) {
                // ignore
            }
            if (!completed.get()) {
                emitter.completeWithError(e);
            }
        }
    }

    private void sendAnalyzeEvent(SseEmitter emitter, String type, String delta) {
        try {
            emitter.send(SseEmitter.event().data(JSONUtil.toJsonStr(Map.of(
                    "type", type,
                    "delta", delta
            ))));
        } catch (Exception e) {
            log.debug("SSE analyze send failed");
        }
    }

    @Override
    public SseEmitter generateStream(OntologyGenerateDTO dto) {
        validateDsExists(dto.getDsId());
        if (dto.getModelId() == null) {
            throw new ParamErrorException("请选择模型");
        }
        SchemaReadyVO ready = checkSchemaReady(dto.getDsId());
        if (!ready.isReady()) {
            throw new ParamErrorException(ready.getMessage());
        }

        OntologyExistsVO exists = ontologyService.exists(dto.getDsId());
        if (exists.isExists()) {
            throw new ParamErrorException("该数据源已有本体，请先删除后再重新生成");
        }

        OntologyChatSessionVO session = chatTraceService.getSession(dto.getDsId());
        // 兼容历史脏数据：content 空但 thinking 有内容时自动修复
        if (session != null && StrUtil.isBlank(session.getAnalyzeContent())
                && StrUtil.isNotBlank(session.getAnalyzeThinking())) {
            chatTraceService.saveAnalyzeResult(dto.getDsId(),
                    session.getModelId() != null ? session.getModelId() : dto.getModelId(),
                    session.getAnalyzeThinking(), session.getAnalyzeThinking());
            session = chatTraceService.getSession(dto.getDsId());
        }
        if (session == null || StrUtil.isBlank(session.getAnalyzeContent())) {
            throw new ParamErrorException("请先完成「先分析」");
        }

        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        taskProgressExecutor.execute(() -> runGenerateGraph(dto, emitter));
        return emitter;
    }

    private void runGenerateGraph(OntologyGenerateDTO dto, SseEmitter emitter) {
        String runId = IdUtil.simpleUUID();
        AtomicInteger sortNo = new AtomicInteger(0);
        Map<String, StringBuilder> thinkingBuf = new HashMap<>();
        Map<String, StringBuilder> contentBuf = new HashMap<>();
        Map<String, Long> lastPersistAt = new HashMap<>();

        chatTraceService.beginGenerate(dto.getDsId(), dto.getModelId(), dto.getUserNote());

        StepEmitter stepEmitter = new StepEmitter(event -> {
            // 先推 SSE，落库异步+节流，避免远程 MySQL 拖垮页面实时输出
            try {
                emitter.send(SseEmitter.event().data(JSONUtil.toJsonStr(event)));
            } catch (Exception e) {
                log.debug("SSE step send failed, dsId={}", dto.getDsId());
            }
            try {
                persistStepEvent(dto.getDsId(), event, sortNo, thinkingBuf, contentBuf, lastPersistAt);
            } catch (Exception e) {
                log.warn("persist step event failed: {}", e.getMessage());
            }
        });
        StepEmitter.bind(runId, stepEmitter);

        Map<String, Object> init = new HashMap<>();
        init.put(OntologyState.RUN_ID, runId);
        init.put(OntologyState.DS_ID, dto.getDsId());
        init.put(OntologyState.MODEL_ID, dto.getModelId());
        // 把已有分析结论带入规划上下文
        OntologyChatSessionVO session = chatTraceService.getSession(dto.getDsId());
        String note = StrUtil.blankToDefault(dto.getUserNote(), "");
        if (session != null && StrUtil.isNotBlank(session.getAnalyzeContent())) {
            note = (StrUtil.isBlank(note) ? "" : note + "\n\n")
                    + "【已有分析结论】\n" + session.getAnalyzeContent();
        }
        init.put(OntologyState.USER_NOTE, note);
        var scope = resolveScopeOrAll(dto.getDsId(), dto.getTables());
        String brief = supplementBriefService.ensureBrief(dto.getDsId(), dto.getModelId(), dto.getUserNote(), scope);
        init.put(OntologyState.SUPPLEMENT_BRIEF, brief);
        init.put(OntologyState.SELECTED_TABLES_JSON, OntologyTableRefs.toJson(scope));
        chatTraceService.saveSelectedTables(dto.getDsId(), dto.getModelId(), OntologyTableRefs.toJson(scope));

        try {
            graphFactory.getCompiledGraph().invoke(init);
            chatTraceService.markGenerated(dto.getDsId());
            emitter.complete();
        } catch (Exception e) {
            log.error("本体生成失败, dsId={}", dto.getDsId(), e);
            try {
                stepEmitter.error("generate", "本体生成", e.getMessage());
                emitter.complete();
            } catch (Exception ex) {
                log.error("SSE complete failed", ex);
                emitter.completeWithError(ex);
            }
        } finally {
            StepEmitter.unbind(runId);
        }
    }

    private void persistStepEvent(String dsId, Map<String, Object> event, AtomicInteger sortNo,
                                  Map<String, StringBuilder> thinkingBuf,
                                  Map<String, StringBuilder> contentBuf,
                                  Map<String, Long> lastPersistAt) {
        String type = String.valueOf(event.get("type"));
        String stepId = String.valueOf(event.getOrDefault("stepId", "unknown"));
        String title = String.valueOf(event.getOrDefault("title", stepId));
        String status = String.valueOf(event.getOrDefault("status", "running"));

        thinkingBuf.computeIfAbsent(stepId, k -> new StringBuilder());
        contentBuf.computeIfAbsent(stepId, k -> new StringBuilder());

        if ("step_start".equals(type)) {
            chatTraceService.upsertStep(dsId, "generate", stepId, title, "running",
                    "", "", null, sortNo.getAndIncrement());
            lastPersistAt.put(stepId, System.currentTimeMillis());
            return;
        }

        if ("step_delta".equals(type)) {
            Object th = event.get("thinking");
            Object ct = event.get("content");
            if (th != null) {
                thinkingBuf.get(stepId).append(th);
            }
            if (ct != null) {
                contentBuf.get(stepId).append(ct);
            }
            long now = System.currentTimeMillis();
            Long last = lastPersistAt.get(stepId);
            if (last != null && now - last < STEP_PERSIST_INTERVAL_MS) {
                return;
            }
            lastPersistAt.put(stepId, now);
            chatTraceService.upsertStep(dsId, "generate", stepId, title, "running",
                    thinkingBuf.get(stepId).toString(),
                    contentBuf.get(stepId).toString(),
                    null, 0);
            return;
        }

        if ("step_end".equals(type) || "error".equals(type) || "done".equals(type)) {
            if ("step_end".equals(type) || "error".equals(type)) {
                chatTraceService.upsertStep(dsId, "generate", stepId, title,
                        "error".equals(type) ? "failed" : status,
                        thinkingBuf.get(stepId).toString(),
                        contentBuf.get(stepId).toString(),
                        event.get("result"), 0);
            }
        }
    }

    private java.util.List<com.cmict.ontology.model.OntologyTableRef> resolveScope(
            String dsId, java.util.List<com.cmict.dbapi.model.dto.DataSourceTableRefDTO> incoming) {
        var fromDto = OntologyTableRefs.fromDto(incoming);
        if (!fromDto.isEmpty()) {
            return fromDto;
        }
        OntologyChatSessionVO session = chatTraceService.getSession(dsId);
        if (session != null) {
            return OntologyTableRefs.fromJson(session.getSelectedTablesJson());
        }
        return java.util.List.of();
    }

    private java.util.List<com.cmict.ontology.model.OntologyTableRef> resolveScopeOrAll(
            String dsId, java.util.List<com.cmict.dbapi.model.dto.DataSourceTableRefDTO> incoming) {
        var scope = resolveScope(dsId, incoming);
        if (!scope.isEmpty()) {
            return scope;
        }
        DataSourcePreviewVO inventory = dataSourceObjectService.inventoryScanned(dsId);
        java.util.List<com.cmict.ontology.model.OntologyTableRef> all = new java.util.ArrayList<>();
        if (inventory != null && inventory.getTables() != null) {
            for (var t : inventory.getTables()) {
                all.add(com.cmict.ontology.model.OntologyTableRef.of(t.getTableSchema(), t.getTableName()));
            }
        }
        return all;
    }

    private String buildAnalyzeUserExtra(String userNote, String brief) {
        StringBuilder sb = new StringBuilder();
        if (StrUtil.isNotBlank(userNote)) {
            sb.append("用户补充说明：\n").append(userNote).append("\n\n");
        }
        String compact = supplementBriefService.compactForAnalyze(brief);
        if (StrUtil.isNotBlank(compact)) {
            sb.append("【补充简报】\n").append(compact).append("\n\n");
        }
        return sb.toString();
    }

    private void validateDsExists(String dsId) {
        if (StrUtil.isBlank(dsId) || dataSourceService.getById(dsId) == null) {
            throw new ParamErrorException("数据源不存在");
        }
    }
}
