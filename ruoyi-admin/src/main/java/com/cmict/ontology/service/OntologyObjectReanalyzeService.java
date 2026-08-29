package com.cmict.ontology.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.dbapi.entity.DataSourceObject;
import com.cmict.dbapi.entity.DataSourceObjectProperty;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.ontology.model.dto.OntologyObjectReanalyzeDTO;
import com.cmict.ontology.model.dto.OntologyObjectUpdateDTO;
import com.cmict.ontology.model.vo.OntologyObjectVO;
import com.cmict.ontology.service.impl.OntologyChatClientFactory;
import com.cmict.ontology.util.JsonParseUtil;
import com.cmict.ontology.util.OntologyLlmStreamUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Reanalyze one object: rewrite field semantics only, keep domain/relations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OntologyObjectReanalyzeService {

    private static final long SSE_TIMEOUT_MS = 1_800_000L;
    private static final int MAX_FILES = 5;
    private static final int MAX_FILE_CHARS = 80_000;
    private static final int MAX_TOTAL_FILE_CHARS = 200_000;

    private static final String ANALYZE_PROMPT = ""
            + "You are an ontology assistant. Analyze ONLY this one object table. "
            + "Do not discuss domain grouping or relations to other objects. "
            + "Based on scanned table/columns/comments and the previous object ontology, write Chinese Markdown covering:\n"
            + "1. Business meaning (one-sentence definition + key rules)\n"
            + "2. Field role suggestions (IDENTIFIER / BUSINESS_KEY / ATTRIBUTE / DIMENSION / MEASURE / TIME / STATUS)\n"
            + "3. Synonyms, enums, filters that need complement or correction\n"
            + "4. What looks inaccurate in the previous ontology\n"
            + "Think briefly internally, then output structured Markdown. Do not output JSON.";

    private static final String GENERATE_PROMPT = ""
            + "You are an ontology assistant. Rebuild THIS object-level ontology from scanned schema, "
            + "the preliminary analysis, user notes, and the previous version.\n"
            + "Output ONE JSON object only, no Markdown fence, no explanation. Structure:\n"
            + "{\n"
            + "  \"ontologyVersion\":\"1.0\",\n"
            + "  \"object\":{\n"
            + "    \"id\":\"must equal given objectCode\",\n"
            + "    \"type\":\"Object\",\n"
            + "    \"name\":\"Chinese name\",\n"
            + "    \"domainId\":\"must equal given domainId\",\n"
            + "    \"description\":\"business description\",\n"
            + "    \"semantic\":{\"businessDefinition\":\"...\",\"synonyms\":[\"synonym\"]},\n"
            + "    \"grounding\":{\n"
            + "      \"schema\":\"schema\",\n"
            + "      \"primaryTable\":\"real table\",\n"
            + "      \"primaryKey\":{\"property\":\"propId\",\"column\":\"col\"},\n"
            + "      \"businessKey\":{\"property\":\"propId\",\"column\":\"col\"}\n"
            + "    },\n"
            + "    \"properties\":[\n"
            + "      {\n"
            + "        \"id\":\"snake_case\",\n"
            + "        \"name\":\"Chinese name\",\n"
            + "        \"role\":\"IDENTIFIER|BUSINESS_KEY|ATTRIBUTE|DIMENSION|MEASURE|TIME|STATUS\",\n"
            + "        \"semantic\":{\"description\":\"...\",\"synonyms\":[]},\n"
            + "        \"valueMapping\":{},\n"
            + "        \"physical\":{\"table\":\"real table\",\"column\":\"real column\",\"dataType\":\"varchar|bigint|...\",\"length\":null,\"nullable\":true}\n"
            + "      }\n"
            + "    ],\n"
            + "    \"rules\":{\"defaultFilter\":\"\",\"deletedField\":\"\",\"deletedValue\":\"\"}\n"
            + "  }\n"
            + "}\n"
            + "Rules:\n"
            + "1. Do not change object.id, object.type, object.domainId\n"
            + "2. Do not invent columns; properties must cover every scanned column\n"
            + "3. grounding.primaryTable / physical.table/column must come from scan result\n"
            + "4. Do not output relations or actions; do not change other objects or domains\n"
            + "5. Absorb user corrections to the previous ontology\n"
            + "6. MUST write enums into properties[].valueMapping as {\"CODE\":\"Chinese label\"} "
            + "when user notes, uploaded files, schema enum=, or inferredEnum provide them. "
            + "Do not leave valueMapping empty in that case. "
            + "physical.column MUST be the real scanned column name so enums can be merged.\n"
            + "7. valueMapping keys are stored codes; values are business labels. Do not invent codes.";

    private final SchemaContextService schemaContextService;
    private final OntologyTableProfileService tableProfileService;
    private final IOntologyService ontologyService;
    private final IDataSourceService dataSourceService;
    private final OntologyChatClientFactory chatClientFactory;

    @Autowired
    @Qualifier("taskProgressExecutor")
    private Executor taskProgressExecutor;

    public SseEmitter analyzeStream(OntologyObjectReanalyzeDTO dto) {
        Context ctx = prepare(dto);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        taskProgressExecutor.execute(() -> runAnalyze(dto, ctx, emitter));
        return emitter;
    }

    public SseEmitter generateStream(OntologyObjectReanalyzeDTO dto) {
        Context ctx = prepare(dto);
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        taskProgressExecutor.execute(() -> runGenerate(dto, ctx, emitter));
        return emitter;
    }

    private Context prepare(OntologyObjectReanalyzeDTO dto) {
        if (dto == null || StrUtil.isBlank(dto.getDsId()) || dataSourceService.getById(dto.getDsId()) == null) {
            throw new ParamErrorException("datasource not found");
        }
        if (dto.getModelId() == null) {
            throw new ParamErrorException("modelId is required");
        }
        OntologyObjectVO current = ontologyService.getObject(dto.getDsId(), dto.getObjectCode());
        JSONObject prevDoc = current.getObjectJson() instanceof JSONObject jo
                ? jo
                : JSONUtil.parseObj(JSONUtil.toJsonStr(current.getObjectJson()));
        JSONObject prevObj = prevDoc.getJSONObject("object");
        if (prevObj == null) {
            throw new ParamErrorException("object node missing");
        }
        String table = resolveTable(prevObj);
        String profile = tableProfileService.profileForTable(dto.getDsId(), table);
        String schemaText = schemaContextService.buildSchemaTextForTable(dto.getDsId(), table);
        if (StrUtil.isNotBlank(profile)) {
            schemaText = schemaText + "\n" + profile;
        }
        if (StrUtil.isBlank(schemaText)) {
            throw new ParamErrorException("scanned table not found, please scan datasource first");
        }
        DataSourceObject scanned = schemaContextService.findObjectByTable(dto.getDsId(), table);
        List<DataSourceObjectProperty> columns = schemaContextService.listColumnsForTable(dto.getDsId(), table);
        return new Context(prevDoc, prevObj, table, schemaText, scanned, columns);
    }

    private void runAnalyze(OntologyObjectReanalyzeDTO dto, Context ctx, SseEmitter emitter) {
        AtomicBoolean completed = new AtomicBoolean(false);
        try {
            String userMessage = "objectCode=" + dto.getObjectCode()
                    + "\nobjectName=" + StrUtil.blankToDefault(ctx.prevObj.getStr("name"), "")
                    + "\nPlease answer in Chinese Markdown.\n\n"
                    + buildUserExtra(dto)
                    + "[previous object ontology]\n" + compactPrevious(ctx.prevDoc)
                    + "\n\n" + ctx.schemaText;
            OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                    dto.getModelId(),
                    OntologyLlmStreamUtil.StreamOptions.builder()
                            .disableThinking(false)
                            .reasoningEffort("low")
                            .requestTimeoutSeconds(600)
                            .build(),
                    ANALYZE_PROMPT,
                    userMessage,
                    new OntologyLlmStreamUtil.TokenSink() {
                        @Override
                        public void onThinking(String delta) {
                            send(emitter, Map.of("type", "thinking", "delta", delta));
                        }

                        @Override
                        public void onContent(String delta) {
                            send(emitter, Map.of("type", "content", "delta", delta));
                        }
                    }
            );
            Map<String, Object> done = new LinkedHashMap<>();
            done.put("type", "done");
            done.put("thinking", streamed.getThinking());
            done.put("content", streamed.getContent());
            send(emitter, done);
            completed.set(true);
            emitter.complete();
        } catch (Exception e) {
            log.error("object analyze failed dsId={} object={}", dto.getDsId(), dto.getObjectCode(), e);
            fail(emitter, e, completed);
        }
    }

    private void runGenerate(OntologyObjectReanalyzeDTO dto, Context ctx, SseEmitter emitter) {
        AtomicBoolean completed = new AtomicBoolean(false);
        try {
            String lockedDomain = StrUtil.blankToDefault(ctx.prevObj.getStr("domainId"), "");
            send(emitter, Map.of("type", "phase", "phase", "llm"));
            String userMessage = "objectCode=" + dto.getObjectCode()
                    + "\ndomainId=" + lockedDomain + " (do not change)"
                    + "\nprimaryTable=" + ctx.table + " (do not invent)"
                    + "\nOutput object-level JSON only. Chinese names/descriptions.\n"
                    + "If user notes / files / schema enum= contain code-label pairs, "
                    + "write them into the matching property's valueMapping "
                    + "and always set physical.column to the scanned column name.\n\n"
                    + buildUserExtra(dto)
                    + "[previous object ontology]\n" + compactPrevious(ctx.prevDoc)
                    + "\n\n" + ctx.schemaText;
            OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                    dto.getModelId(),
                    OntologyLlmStreamUtil.StreamOptions.builder()
                            .disableThinking(false)
                            .reasoningEffort("low")
                            .requestTimeoutSeconds(900)
                            .build(),
                    GENERATE_PROMPT,
                    userMessage,
                    new OntologyLlmStreamUtil.TokenSink() {
                        @Override
                        public void onThinking(String delta) {
                            send(emitter, Map.of("type", "thinking", "delta", delta));
                        }

                        @Override
                        public void onContent(String delta) {
                            send(emitter, Map.of("type", "content", "delta", delta));
                        }
                    }
            );
            send(emitter, Map.of("type", "phase", "phase", "merge"));
            String raw = StrUtil.blankToDefault(streamed.getContent(), streamed.getThinking());
            JSONObject generated = JsonParseUtil.parseObject(raw);
            JSONObject merged = mergeObjectDoc(ctx, generated, dto.getObjectCode(), lockedDomain);

            OntologyObjectUpdateDTO update = new OntologyObjectUpdateDTO();
            update.setDsId(dto.getDsId());
            update.setObjectCode(dto.getObjectCode());
            update.setObjectJson(merged);
            ontologyService.updateObject(update);

            Map<String, Object> done = new LinkedHashMap<>();
            done.put("type", "done");
            done.put("objectJson", merged);
            send(emitter, done);
            completed.set(true);
            emitter.complete();
        } catch (Exception e) {
            log.error("object regenerate failed dsId={} object={}", dto.getDsId(), dto.getObjectCode(), e);
            fail(emitter, e, completed);
        }
    }

    private JSONObject mergeObjectDoc(Context ctx, JSONObject generated, String objectCode, String lockedDomain) {
        JSONObject genObj = generated == null ? null : generated.getJSONObject("object");
        if (genObj == null && generated != null && "Object".equals(generated.getStr("type"))) {
            genObj = generated;
        }
        if (genObj == null) {
            throw new ParamErrorException("invalid object ontology JSON from model");
        }

        JSONObject result = JSONUtil.parseObj(ctx.prevDoc.toString());
        JSONObject obj = JSONUtil.parseObj(ctx.prevObj.toString());
        obj.set("id", objectCode);
        obj.set("type", "Object");
        obj.set("domainId", lockedDomain);
        if (StrUtil.isNotBlank(genObj.getStr("name"))) {
            obj.set("name", genObj.getStr("name"));
        }
        if (genObj.getStr("description") != null) {
            obj.set("description", genObj.getStr("description"));
        }
        if (genObj.getJSONObject("semantic") != null) {
            obj.set("semantic", genObj.getJSONObject("semantic"));
        }
        if (genObj.getJSONObject("rules") != null) {
            obj.set("rules", genObj.getJSONObject("rules"));
        }

        JSONObject prevGround = obj.getJSONObject("grounding");
        if (prevGround == null) {
            prevGround = new JSONObject(true);
        }
        JSONObject genGround = genObj.getJSONObject("grounding");
        String schema = ctx.scanned != null ? StrUtil.nullToEmpty(ctx.scanned.getTableSchema()) : prevGround.getStr("schema");
        prevGround.set("schema", schema);
        prevGround.set("primaryTable", ctx.table);
        if (genGround != null) {
            copyKeyIfColumnExists(prevGround, genGround, "primaryKey", ctx.columns);
            copyKeyIfColumnExists(prevGround, genGround, "businessKey", ctx.columns);
        }
        obj.set("grounding", prevGround);
        obj.set("table", ctx.table);
        obj.set("properties", mergeProperties(ctx, obj.getJSONArray("properties"), genObj.getJSONArray("properties")));

        result.set("ontologyVersion", StrUtil.blankToDefault(result.getStr("ontologyVersion"), "1.0"));
        result.set("object", obj);
        if (result.getJSONArray("relations") == null) {
            result.set("relations", new JSONArray());
        }
        if (result.getJSONArray("actions") == null) {
            result.set("actions", new JSONArray());
        }
        return result;
    }

    private JSONArray mergeProperties(Context ctx, JSONArray prevProps, JSONArray genProps) {
        Map<String, JSONObject> prevByCol = indexByColumn(prevProps);
        Map<String, JSONObject> genByCol = indexByColumn(genProps);
        JSONArray out = new JSONArray();
        if (ctx.columns != null && !ctx.columns.isEmpty()) {
            for (DataSourceObjectProperty col : ctx.columns) {
                String key = normalizeCol(col.getColumnName());
                JSONObject prev = prevByCol.get(key);
                if (prev == null) {
                    prev = prevByCol.get(normalizeCol(toSnake(col.getColumnName())));
                }
                JSONObject gen = lookupGen(genByCol, col.getColumnName());
                out.add(buildProperty(col, prev, gen, ctx.table));
            }
            return out;
        }
        if (prevProps != null) {
            for (int i = 0; i < prevProps.size(); i++) {
                JSONObject prev = prevProps.getJSONObject(i);
                String col = physicalColumn(prev);
                JSONObject gen = StrUtil.isNotBlank(col) ? lookupGen(genByCol, col) : null;
                out.add(overlaySemantic(prev, gen));
            }
        }
        return out;
    }

    private JSONObject buildProperty(DataSourceObjectProperty col, JSONObject prev, JSONObject gen, String table) {
        JSONObject prop = prev != null ? JSONUtil.parseObj(prev.toString()) : (gen != null ? JSONUtil.parseObj(gen.toString()) : new JSONObject(true));
        if (StrUtil.isBlank(prop.getStr("id"))) {
            prop.set("id", toSnake(col.getColumnName()));
        }
        if (gen != null && StrUtil.isNotBlank(gen.getStr("name"))) {
            prop.set("name", gen.getStr("name"));
        } else if (StrUtil.isBlank(prop.getStr("name"))) {
            prop.set("name", StrUtil.blankToDefault(col.getColumnComment(), col.getColumnName()));
        }
        if (gen != null && StrUtil.isNotBlank(gen.getStr("role"))) {
            prop.set("role", gen.getStr("role"));
        } else if (StrUtil.isBlank(prop.getStr("role"))) {
            prop.set("role", Integer.valueOf(1).equals(col.getIsPk()) ? "IDENTIFIER" : "ATTRIBUTE");
        }
        if (gen != null && gen.getJSONObject("semantic") != null) {
            prop.set("semantic", gen.getJSONObject("semantic"));
        } else if (prop.getJSONObject("semantic") == null) {
            JSONObject semantic = new JSONObject(true);
            semantic.set("description", StrUtil.blankToDefault(col.getDescription(), col.getColumnComment()));
            semantic.set("synonyms", new JSONArray());
            prop.set("semantic", semantic);
        }
        JSONObject mapping = firstNonEmptyMapping(
                extractValueMapping(gen),
                extractValueMapping(prev),
                coerceMapping(col.getEnumValues())
        );
        if (mapping != null) {
            prop.set("valueMapping", mapping);
        }
        JSONObject physical = prop.getJSONObject("physical");
        if (physical == null) {
            physical = new JSONObject(true);
        }
        physical.set("table", table);
        physical.set("column", col.getColumnName());
        physical.set("dataType", col.getDataType());
        physical.set("nullable", !Integer.valueOf(0).equals(col.getIsNullable()));
        prop.set("physical", physical);
        return prop;
    }

    private JSONObject overlaySemantic(JSONObject prev, JSONObject gen) {
        JSONObject prop = JSONUtil.parseObj(prev.toString());
        if (gen == null) {
            return prop;
        }
        if (StrUtil.isNotBlank(gen.getStr("name"))) {
            prop.set("name", gen.getStr("name"));
        }
        if (StrUtil.isNotBlank(gen.getStr("role"))) {
            prop.set("role", gen.getStr("role"));
        }
        if (gen.getJSONObject("semantic") != null) {
            prop.set("semantic", gen.getJSONObject("semantic"));
        }
        JSONObject mapping = firstNonEmptyMapping(extractValueMapping(gen), extractValueMapping(prev));
        if (mapping != null) {
            prop.set("valueMapping", mapping);
        }
        return prop;
    }

    private void copyKeyIfColumnExists(JSONObject target, JSONObject source, String key, List<DataSourceObjectProperty> columns) {
        JSONObject node = source.getJSONObject(key);
        if (node == null || StrUtil.isBlank(node.getStr("column"))) {
            return;
        }
        String col = node.getStr("column");
        boolean exists = columns != null && columns.stream().anyMatch(c -> equalsIgnore(c.getColumnName(), col));
        if (exists) {
            target.set(key, node);
        }
    }

    private Map<String, JSONObject> indexByColumn(JSONArray arr) {
        Map<String, JSONObject> map = new LinkedHashMap<>();
        if (arr == null) {
            return map;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null) {
                continue;
            }
            putIndex(map, physicalColumn(item), item);
            putIndex(map, item.getStr("column"), item);
            putIndex(map, item.getStr("id"), item);
        }
        return map;
    }

    private void putIndex(Map<String, JSONObject> map, String key, JSONObject item) {
        if (StrUtil.isBlank(key)) {
            return;
        }
        map.putIfAbsent(normalizeCol(key), item);
        map.putIfAbsent(normalizeCol(toSnake(key)), item);
    }

    private JSONObject lookupGen(Map<String, JSONObject> genByCol, String columnName) {
        if (genByCol == null || StrUtil.isBlank(columnName)) {
            return null;
        }
        JSONObject hit = genByCol.get(normalizeCol(columnName));
        if (hit != null) {
            return hit;
        }
        return genByCol.get(normalizeCol(toSnake(columnName)));
    }

    private String physicalColumn(JSONObject prop) {
        if (prop == null) {
            return "";
        }
        JSONObject physical = prop.getJSONObject("physical");
        if (physical != null && StrUtil.isNotBlank(physical.getStr("column"))) {
            return physical.getStr("column");
        }
        return StrUtil.nullToEmpty(prop.getStr("column"));
    }

    private JSONObject extractValueMapping(JSONObject prop) {
        if (prop == null) {
            return null;
        }
        JSONObject mapping = coerceMapping(prop.get("valueMapping"));
        if (!isEmptyMapping(mapping)) {
            return mapping;
        }
        mapping = coerceMapping(prop.get("enumValues"));
        if (!isEmptyMapping(mapping)) {
            return mapping;
        }
        mapping = coerceMapping(prop.get("enums"));
        if (!isEmptyMapping(mapping)) {
            return mapping;
        }
        JSONObject constraints = prop.getJSONObject("constraints");
        if (constraints != null) {
            mapping = firstNonEmptyMapping(
                    coerceMapping(constraints.get("valueMapping")),
                    coerceMapping(constraints.get("enum")),
                    coerceMapping(constraints.get("enums")),
                    coerceMapping(constraints.get("enumValues"))
            );
            if (mapping != null) {
                return mapping;
            }
        }
        return null;
    }

    @SafeVarargs
    private final JSONObject firstNonEmptyMapping(JSONObject... candidates) {
        if (candidates == null) {
            return null;
        }
        for (JSONObject candidate : candidates) {
            if (!isEmptyMapping(candidate)) {
                return candidate;
            }
        }
        return null;
    }

    private boolean isEmptyMapping(JSONObject mapping) {
        return mapping == null || mapping.isEmpty();
    }

    private JSONObject coerceMapping(Object raw) {
        JSONObject out = new JSONObject(true);
        if (raw == null) {
            return out;
        }
        if (raw instanceof JSONObject jo) {
            for (String key : jo.keySet()) {
                if (StrUtil.isNotBlank(key) && jo.get(key) != null) {
                    out.set(key, String.valueOf(jo.get(key)));
                }
            }
            return out;
        }
        if (raw instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (e.getKey() != null && e.getValue() != null) {
                    out.set(String.valueOf(e.getKey()), String.valueOf(e.getValue()));
                }
            }
            return out;
        }
        if (raw instanceof JSONArray arr) {
            for (int i = 0; i < arr.size(); i++) {
                Object item = arr.get(i);
                if (item instanceof JSONObject jo) {
                    String code = firstStr(jo, "code", "value", "key", "id", "enumValue");
                    String label = firstStr(jo, "label", "name", "meaning", "text", "desc", "description");
                    if (StrUtil.isBlank(code) && StrUtil.isNotBlank(label)) {
                        code = label;
                    }
                    if (StrUtil.isNotBlank(code)) {
                        out.set(code, StrUtil.blankToDefault(label, code));
                    }
                } else if (item != null) {
                    parseEnumPair(String.valueOf(item), out);
                }
            }
            return out;
        }
        parseEnumString(String.valueOf(raw), out);
        return out;
    }

    private String firstStr(JSONObject jo, String... keys) {
        for (String key : keys) {
            String val = jo.getStr(key);
            if (StrUtil.isNotBlank(val)) {
                return val;
            }
        }
        return "";
    }

    private void parseEnumString(String text, JSONObject out) {
        if (StrUtil.isBlank(text)) {
            return;
        }
        String t = text.trim();
        if ((t.startsWith("{") && t.endsWith("}")) || (t.startsWith("[") && t.endsWith("]"))) {
            try {
                JSONObject nested = coerceMapping(JSONUtil.parse(t));
                if (!isEmptyMapping(nested)) {
                    for (String key : nested.keySet()) {
                        out.set(key, nested.getStr(key));
                    }
                    return;
                }
            } catch (Exception ignored) {
                // fall through to pair parsing
            }
        }
        String[] parts = t.split("[\\n;]+");
        boolean hasPairs = t.contains("=") || t.contains(":") || t.contains("：");
        if (parts.length == 1 && t.contains(",") && hasPairs) {
            parts = t.split(",");
        }
        for (String part : parts) {
            parseEnumPair(part.trim(), out);
        }
    }

    private void parseEnumPair(String part, JSONObject out) {
        if (StrUtil.isBlank(part)) {
            return;
        }
        int idx = indexOfMappingSep(part);
        if (idx <= 0 || idx >= part.length() - 1) {
            return;
        }
        String code = part.substring(0, idx).trim();
        String label = part.substring(idx + 1).trim();
        if (StrUtil.isNotBlank(code)) {
            out.set(code, StrUtil.blankToDefault(label, code));
        }
    }

    private int indexOfMappingSep(String part) {
        int eq = part.indexOf('=');
        int cn = part.indexOf('：');
        int colon = part.indexOf(':');
        int best = -1;
        for (int i : new int[]{eq, cn, colon}) {
            if (i > 0 && (best < 0 || i < best)) {
                best = i;
            }
        }
        return best;
    }

    private String resolveTable(JSONObject obj) {
        String table = obj.getStr("table");
        if (StrUtil.isBlank(table)) {
            JSONObject grounding = obj.getJSONObject("grounding");
            if (grounding != null) {
                table = grounding.getStr("primaryTable");
            }
        }
        return StrUtil.nullToEmpty(table);
    }

    private String buildUserExtra(OntologyObjectReanalyzeDTO dto) {
        StringBuilder sb = new StringBuilder();
        if (StrUtil.isNotBlank(dto.getUserNote())) {
            sb.append("[user notes / corrections]\n").append(dto.getUserNote().trim()).append("\n\n");
        }
        List<OntologyObjectReanalyzeDTO.FileSnippet> files = dto.getFiles();
        if (files == null || files.isEmpty()) {
            return sb.toString();
        }
        if (files.size() > MAX_FILES) {
            throw new ParamErrorException("at most " + MAX_FILES + " files");
        }
        int total = 0;
        sb.append("[uploaded materials]\n");
        for (OntologyObjectReanalyzeDTO.FileSnippet file : files) {
            if (file == null || StrUtil.isBlank(file.getContent())) {
                continue;
            }
            String text = file.getContent();
            if (text.length() > MAX_FILE_CHARS) {
                text = text.substring(0, MAX_FILE_CHARS);
            }
            total += text.length();
            if (total > MAX_TOTAL_FILE_CHARS) {
                throw new ParamErrorException("uploaded text too long");
            }
            sb.append("## ").append(StrUtil.blankToDefault(file.getFileName(), "unnamed")).append("\n");
            sb.append(text).append("\n\n");
        }
        return sb.toString();
    }

    private String compactPrevious(JSONObject prevDoc) {
        String json = prevDoc.toString();
        if (json.length() > 24_000) {
            return json.substring(0, 24_000) + "\n...(truncated)";
        }
        return json;
    }

    private String normalizeCol(String col) {
        return col == null ? "" : col.trim().toLowerCase(Locale.ROOT);
    }

    private boolean equalsIgnore(String a, String b) {
        return StrUtil.isNotBlank(a) && StrUtil.isNotBlank(b) && a.equalsIgnoreCase(b);
    }

    private String toSnake(String name) {
        if (StrUtil.isBlank(name)) {
            return "field";
        }
        return name.replaceAll("([a-z])([A-Z])", "$1_$2")
                .replaceAll("[^a-zA-Z0-9]+", "_")
                .replaceAll("^_+|_+$", "")
                .toLowerCase(Locale.ROOT);
    }

    private void send(SseEmitter emitter, Map<String, ?> payload) {
        try {
            emitter.send(SseEmitter.event().data(JSONUtil.toJsonStr(payload)));
        } catch (Exception e) {
            log.debug("SSE reanalyze send failed");
        }
    }

    private void fail(SseEmitter emitter, Exception e, AtomicBoolean completed) {
        try {
            emitter.send(SseEmitter.event().data(JSONUtil.toJsonStr(Map.of(
                    "type", "error",
                    "message", StrUtil.blankToDefault(e.getMessage(), "failed")
            ))));
        } catch (Exception ignored) {
            // ignore
        }
        if (!completed.get()) {
            emitter.completeWithError(e);
        }
    }

    record Context(JSONObject prevDoc,
                   JSONObject prevObj,
                   String table,
                   String schemaText,
                   DataSourceObject scanned,
                   List<DataSourceObjectProperty> columns) {
    }
}
