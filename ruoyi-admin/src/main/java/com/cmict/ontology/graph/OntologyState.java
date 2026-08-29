package com.cmict.ontology.graph;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.cmict.ontology.model.OntologyTask;
import com.cmict.ontology.util.JsonParseUtil;
import org.bsc.langgraph4j.state.AgentState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * LangGraph 状态只放可安全序列化的基础类型。
 * tasks 以 JSON 字符串存储，避免 DevTools RestartClassLoader 下 ClassCastException。
 */
public class OntologyState extends AgentState {

    public static final String RUN_ID = "runId";
    public static final String DS_ID = "dsId";
    public static final String MODEL_ID = "modelId";
    public static final String USER_NOTE = "userNote";
    public static final String SUPPLEMENT_BRIEF = "supplementBrief";
    public static final String SCHEMA_TEXT = "schemaText";
    public static final String SELECTED_TABLES_JSON = "selectedTablesJson";
    public static final String TASKS_JSON = "tasksJson";
    public static final String PARTIAL_ONTOLOGIES = "partialOntologies";
    public static final String FINAL_ONTOLOGY_JSON = "finalOntologyJson";
    public static final String ERROR = "error";

    public OntologyState(Map<String, Object> initData) {
        super(initData);
    }

    public String runId() {
        return value(RUN_ID).map(Object::toString).orElse(null);
    }

    public String dsId() {
        return value(DS_ID).map(Object::toString).orElse(null);
    }

    public Long modelId() {
        return value(MODEL_ID).map(v -> v instanceof Long l ? l : Long.parseLong(v.toString())).orElse(null);
    }

    public String userNote() {
        return value(USER_NOTE).map(Object::toString).orElse(null);
    }

    public String supplementBrief() {
        return value(SUPPLEMENT_BRIEF).map(Object::toString).orElse(null);
    }

    public String schemaText() {
        return value(SCHEMA_TEXT).map(Object::toString).orElse(null);
    }

    public String selectedTablesJson() {
        return value(SELECTED_TABLES_JSON).map(Object::toString).orElse(null);
    }

    public List<OntologyTask> tasks() {
        String json = value(TASKS_JSON).map(Object::toString).orElse(null);
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        // wrap as {"tasks":...} if raw array
        String raw = json.trim();
        if (raw.startsWith("[")) {
            return JsonParseUtil.parseTasks("{\"tasks\":" + raw + "}");
        }
        return JsonParseUtil.parseTasks(raw);
    }

    @SuppressWarnings("unchecked")
    public Map<String, String> partialOntologies() {
        return value(PARTIAL_ONTOLOGIES).map(v -> {
            if (v instanceof Map<?, ?> map) {
                Map<String, String> out = new HashMap<>();
                map.forEach((k, val) -> out.put(String.valueOf(k), val == null ? null : String.valueOf(val)));
                return out;
            }
            return Map.<String, String>of();
        }).orElse(Map.of());
    }

    public String finalOntologyJson() {
        return value(FINAL_ONTOLOGY_JSON).map(Object::toString).orElse(null);
    }

    public StepEmitter stepEmitter() {
        return StepEmitter.require(runId());
    }

    public static Map<String, Object> patch(String key, Object value) {
        Map<String, Object> map = new HashMap<>(1);
        map.put(key, value);
        return map;
    }

    public static Map<String, Object> patchTasks(List<OntologyTask> tasks) {
        return patch(TASKS_JSON, JSONUtil.toJsonStr(Map.of("tasks", tasks)));
    }
}
