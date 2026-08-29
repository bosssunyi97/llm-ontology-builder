package com.cmict.ontology.graph;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.service.ISysPromptService;
import com.cmict.ontology.model.OntologyTask;
import com.cmict.ontology.service.IOntologyService;
import com.cmict.ontology.service.OntologySupplementBriefService;
import com.cmict.ontology.service.OntologyTableProfileService;
import com.cmict.ontology.service.SchemaContextService;
import com.cmict.ontology.service.impl.OntologyChatClientFactory;
import com.cmict.ontology.util.JsonParseUtil;
import com.cmict.ontology.util.OntologyFragmentAssembler;
import com.cmict.ontology.support.OntologyTableRefs;
import com.cmict.ontology.util.OntologyLlmStreamUtil;
import com.cmict.ontology.util.OntologySchemaContract;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.bsc.langgraph4j.CompiledGraph;
import org.bsc.langgraph4j.GraphStateException;
import org.bsc.langgraph4j.StateGraph;
import org.bsc.langgraph4j.action.AsyncNodeAction;
import org.bsc.langgraph4j.action.NodeAction;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

import static org.bsc.langgraph4j.StateGraph.END;
import static org.bsc.langgraph4j.StateGraph.START;

/** 固定骨架：schema_loader -> planner -> workers -> merger -> persist */
@Slf4j
@Component
@RequiredArgsConstructor
public class OntologyGraphFactory {

    private static final String PROMPT_SCHEMA_ANALYZE = "ontology_schema_analyze";
    private static final String PROMPT_PLANNER = "ontology_task_planner";
    private static final String PROMPT_WORKER = "ontology_worker";
    private static final String PROMPT_MERGER = "ontology_merger";

    private final SchemaContextService schemaContextService;
    private final OntologyChatClientFactory chatClientFactory;
    private final ISysPromptService sysPromptService;
    private final IOntologyService ontologyService;
    private final OntologySupplementBriefService supplementBriefService;
    private final OntologyTableProfileService tableProfileService;

    @Autowired
    @Qualifier("agentAsyncExecutor")
    private Executor agentAsyncExecutor;

    private CompiledGraph<OntologyState> compiledGraph;

    @PostConstruct
    public void init() throws GraphStateException {
        StateGraph<OntologyState> graph = new StateGraph<>(OntologyState::new);

        graph.addNode("schema_loader", AsyncNodeAction.node_async(schemaLoader()));
        graph.addNode("planner", AsyncNodeAction.node_async(planner()));
        graph.addNode("workers", AsyncNodeAction.node_async(workers()));
        graph.addNode("merger", AsyncNodeAction.node_async(merger()));
        graph.addNode("persist", AsyncNodeAction.node_async(persist()));

        graph.addEdge(START, "schema_loader");
        graph.addEdge("schema_loader", "planner");
        graph.addEdge("planner", "workers");
        graph.addEdge("workers", "merger");
        graph.addEdge("merger", "persist");
        graph.addEdge("persist", END);

        this.compiledGraph = graph.compile();
        log.info("Ontology LangGraph compiled");
    }

    public CompiledGraph<OntologyState> getCompiledGraph() {
        return compiledGraph;
    }

    private NodeAction<OntologyState> schemaLoader() {
        return state -> {
            StepEmitter emitter = state.stepEmitter();
            emitter.stepStart("schema_loader", "加载 Schema");
            try {
                var scope = OntologyTableRefs.fromJson(state.selectedTablesJson());
                String schemaText = state.schemaText();
                if (StrUtil.isBlank(schemaText)) {
                    schemaText = schemaContextService.buildSchemaText(state.dsId(), scope);
                }
                if (StrUtil.isBlank(schemaText)) {
                    throw new IllegalStateException("Schema 为空，请先完成数据源扫描");
                }
                int tableCount = schemaContextService.countTables(state.dsId(), scope);
                emitter.stepEnd("schema_loader", "加载 Schema", "success",
                        "已加载 " + tableCount + " 张表");
                return OntologyState.patch(OntologyState.SCHEMA_TEXT, schemaText);
            } catch (Exception e) {
                emitter.stepEnd("schema_loader", "加载 Schema", "failed", e.getMessage());
                emitter.error("schema_loader", "加载 Schema", e.getMessage());
                throw e;
            }
        };
    }

    private NodeAction<OntologyState> planner() {
        return state -> {
            StepEmitter emitter = state.stepEmitter();
            emitter.stepStart("planner", "任务规划（自动拆分）");
            try {
                String systemPrompt = requirePrompt(PROMPT_PLANNER);
                String userMessage = buildPlannerUserMessage(state);

                OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                        state.modelId(), false, systemPrompt, userMessage,
                        new OntologyLlmStreamUtil.TokenSink() {
                            @Override
                            public void onThinking(String delta) {
                                emitter.stepDelta("planner", "任务规划（自动拆分）", delta, null);
                            }

                            @Override
                            public void onContent(String delta) {
                                emitter.stepDelta("planner", "任务规划（自动拆分）", null, delta);
                            }
                        });

                List<OntologyTask> tasks = JsonParseUtil.parseTasks(streamed.getContent(), streamed.getThinking());
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("tasks", tasks);
                result.put("taskCount", tasks.size());
                result.put("summary", "已自动拆分为 " + tasks.size() + " 个并行任务");
                emitter.stepEnd("planner", "任务规划（自动拆分）", "success", result);

                return OntologyState.patchTasks(tasks);
            } catch (Exception e) {
                log.error("Planner failed", e);
                emitter.stepEnd("planner", "任务规划（自动拆分）", "failed", e.getMessage());
                emitter.error("planner", "任务规划（自动拆分）", e.getMessage());
                throw e;
            }
        };
    }

    private NodeAction<OntologyState> workers() {
        return state -> {
            StepEmitter emitter = state.stepEmitter();
            List<OntologyTask> tasks = state.tasks();
            if (tasks.isEmpty()) {
                throw new IllegalStateException("Planner 未产出任何任务");
            }

            Map<String, String> partials = new ConcurrentHashMap<>();
            List<CompletableFuture<Void>> futures = new ArrayList<>();

            for (OntologyTask task : tasks) {
                String stepId = "worker_" + task.getTaskId();
                String title = "执行任务：" + task.getTitle();
                emitter.stepStart(stepId, title);

                CompletableFuture<Void> future = CompletableFuture.runAsync(() -> {
                    try {
                        String systemPrompt = requirePrompt(PROMPT_WORKER);
                        String userMessage = buildWorkerUserMessage(state, task);

                        OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                                state.modelId(), false,
                                systemPrompt + "\n\n" + OntologySchemaContract.workerContract(),
                                userMessage,
                                new OntologyLlmStreamUtil.TokenSink() {
                                    @Override
                                    public void onThinking(String delta) {
                                        emitter.stepDelta(stepId, title, delta, null);
                                    }

                                    @Override
                                    public void onContent(String delta) {
                                        emitter.stepDelta(stepId, title, null, delta);
                                    }
                                });

                        String json = JsonParseUtil.stripMarkdownFence(
                                StrUtil.blankToDefault(streamed.getContent(), streamed.getThinking()));
                        partials.put(task.getTaskId(), json);
                        emitter.stepEnd(stepId, title, "success", "对象级本体片段已生成");
                    } catch (Exception e) {
                        log.error("Worker failed taskId={}", task.getTaskId(), e);
                        emitter.stepEnd(stepId, title, "failed", e.getMessage());
                        emitter.error(stepId, title, e.getMessage());
                        throw new RuntimeException(e);
                    }
                }, agentAsyncExecutor);
                futures.add(future);
            }

            CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
            return OntologyState.patch(OntologyState.PARTIAL_ONTOLOGIES, partials);
        };
    }

    private NodeAction<OntologyState> merger() {
        return state -> {
            StepEmitter emitter = state.stepEmitter();
            emitter.stepStart("merger", "合并本体");
            try {
                JSONObject assembled = OntologyFragmentAssembler.assemble(
                        state.partialOntologies(), state.dsId(), state.modelId());
                int objectCount = assembled.getJSONArray("objectDocs") == null
                        ? 0 : assembled.getJSONArray("objectDocs").size();
                if (objectCount == 0) {
                    throw new IllegalStateException("Worker 未产出任何 objectDocs，无法合并");
                }
                emitter.stepDelta("merger", "合并本体", null,
                        "已用代码拼装 " + objectCount + " 个对象级文档，开始宏观润色（不复写 objectDocs）…\n");

                try {
                    String systemPrompt = requirePrompt(PROMPT_MERGER);
                    String userMessage = buildMergerUserMessage(state, assembled);
                    OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                            state.modelId(), false,
                            systemPrompt + "\n\n" + OntologySchemaContract.mergerContract(),
                            userMessage,
                            new OntologyLlmStreamUtil.TokenSink() {
                                @Override
                                public void onThinking(String delta) {
                                    emitter.stepDelta("merger", "合并本体", delta, null);
                                }

                                @Override
                                public void onContent(String delta) {
                                    emitter.stepDelta("merger", "合并本体", null, delta);
                                }
                            });
                    JSONObject overlay = JsonParseUtil.parseObjectOrNull(
                            StrUtil.blankToDefault(streamed.getContent(), streamed.getThinking()));
                    if (overlay != null) {
                        OntologyFragmentAssembler.applyMacroOverlay(assembled, overlay);
                        emitter.stepDelta("merger", "合并本体", null, "\n宏观润色已合并。");
                    } else {
                        log.warn("Merger LLM JSON 无法解析，使用代码拼装结果兜底, dsId={}", state.dsId());
                        emitter.stepDelta("merger", "合并本体", null,
                                "\n宏观润色 JSON 不完整，已回退为代码拼装结果。");
                    }
                } catch (Exception polishEx) {
                    log.warn("Merger LLM polish failed, fallback to code assemble: {}", polishEx.getMessage());
                    emitter.stepDelta("merger", "合并本体", null,
                            "\n宏观润色失败，已回退为代码拼装结果：" + polishEx.getMessage());
                }

                emitter.stepEnd("merger", "合并本体", "success",
                        "对象 " + objectCount + " / 关系 "
                                + (assembled.getJSONArray("relations") == null ? 0 : assembled.getJSONArray("relations").size()));
                return OntologyState.patch(OntologyState.FINAL_ONTOLOGY_JSON, assembled.toString());
            } catch (Exception e) {
                log.error("Merger failed", e);
                emitter.stepEnd("merger", "合并本体", "failed", e.getMessage());
                emitter.error("merger", "合并本体", e.getMessage());
                throw e;
            }
        };
    }

    private NodeAction<OntologyState> persist() {
        return state -> {
            StepEmitter emitter = state.stepEmitter();
            emitter.stepStart("persist", "持久化");
            try {
                String ontologyJson = state.finalOntologyJson();
                JSONObject root = JsonParseUtil.parseObjectOrNull(ontologyJson);
                if (root == null || root.getJSONArray("objectDocs") == null
                        || root.getJSONArray("objectDocs").isEmpty()) {
                    root = OntologyFragmentAssembler.assemble(
                            state.partialOntologies(), state.dsId(), state.modelId());
                }
                String macroId = ontologyService.persistGeneratedOntology(
                        state.dsId(), state.modelId(), root.toString());
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("macroId", macroId);
                payload.put("dsId", state.dsId());
                emitter.stepEnd("persist", "持久化", "success", payload);
                emitter.done(payload);
                return Map.of();
            } catch (Exception e) {
                log.error("Persist failed", e);
                emitter.stepEnd("persist", "持久化", "failed", e.getMessage());
                emitter.error("persist", "持久化", e.getMessage());
                throw e;
            }
        };
    }

    private String buildPlannerUserMessage(OntologyState state) {
        StringBuilder sb = new StringBuilder();
        sb.append("请根据以下数据库 Schema 规划本体生成任务（按业务域自动拆分，相关表放同一任务）。\n\n");
        if (StrUtil.isNotBlank(state.userNote())) {
            sb.append("用户补充说明：\n").append(state.userNote()).append("\n\n");
        }
        appendBrief(sb, "【补充简报（规划用）】", supplementBriefService.compactForPlanner(state.supplementBrief()));
        appendBrief(sb, "【分析阶段上传的文件】", supplementBriefService.formatFilesForPrompt(state.dsId(), 6_000));
        sb.append(state.schemaText());
        sb.append("\n\n重要：最终只输出一个 JSON 对象（不要 Markdown）。");
        sb.append("格式示例：{\"tasks\":[{\"taskId\":\"t1\",\"title\":\"中文标题\",\"domainHint\":\"域\",\"tableNames\":[\"a\"],\"goal\":\"目标\"}]}");
        return sb.toString();
    }

    private String buildWorkerUserMessage(OntologyState state, OntologyTask task) {
        StringBuilder sb = new StringBuilder();
        sb.append("任务：").append(task.getTitle()).append("\n");
        if (StrUtil.isNotBlank(task.getDescription())) {
            sb.append("说明：").append(task.getDescription()).append("\n");
        }
        if (StrUtil.isNotBlank(task.getDomainHint())) {
            sb.append("业务域提示：").append(task.getDomainHint()).append("\n");
        }
        sb.append("\n请严格按「Worker 片段 JSON」契约，为下列表生成 objectDocs（对象级完整本体）及本任务 domains/macroRelations/macroActions。\n");
        sb.append("禁止自行省略 Schema 中已给出的任何列：主键、外键、业务键、状态、时间、删除标记及全部业务字段都必须写入 properties。\n");
        sb.append("样例与 inferredEnum/enum 中的码值必须写入对应属性的 valueMapping。\n");
        appendBrief(sb, "【与本任务表相关的补充简报】",
                supplementBriefService.sliceForTables(state.supplementBrief(), task.getTables()));
        appendBrief(sb, "【分析阶段上传的文件】",
                supplementBriefService.formatFilesForPrompt(state.dsId(), 8_000));
        String profile = tableProfileService.profileForTables(state.dsId(), task.getTables());
        sb.append("相关 Schema：\n");
        sb.append(schemaContextService.buildSchemaTextForTables(
                state.dsId(), task.getTables(), OntologyTableRefs.fromJson(state.selectedTablesJson())));
        if (StrUtil.isNotBlank(profile)) {
            sb.append("\n").append(profile);
        }
        return sb.toString();
    }

    private String buildMergerUserMessage(OntologyState state, JSONObject assembled) {
        StringBuilder sb = new StringBuilder();
        sb.append("下面是代码已拼装好的「宏观目录」（不含 properties / objectDocs）。\n");
        sb.append("请只润色中文名、描述、去重关系，输出轻量宏观 JSON。禁止输出 objectDocs。\n");
        sb.append("dsId=").append(state.dsId()).append("\n");
        if (StrUtil.isNotBlank(state.userNote())) {
            sb.append("用户补充说明：\n").append(state.userNote()).append("\n\n");
        }
        appendBrief(sb, "【补充简报（命名/关系润色）】", supplementBriefService.compactForMerger(state.supplementBrief()));
        sb.append(OntologyFragmentAssembler.compactCatalog(assembled));
        return sb.toString();
    }

    private void appendBrief(StringBuilder sb, String title, String brief) {
        if (StrUtil.isBlank(brief)) {
            return;
        }
        sb.append(title).append("\n").append(brief).append("\n\n");
    }

    private String requirePrompt(String code) {
        SysPrompt prompt = sysPromptService.getByPromptCode(code);
        if (prompt == null || StrUtil.isBlank(prompt.getPromptContent())) {
            throw new IllegalStateException("缺少系统提示词：" + code);
        }
        return prompt.getPromptContent();
    }

    public String getSchemaAnalyzePrompt() {
        return requirePrompt(PROMPT_SCHEMA_ANALYZE);
    }
}
