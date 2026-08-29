package com.cmict.ontology.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.ontology.entity.OntologyBuildMaterial;
import com.cmict.ontology.entity.OntologyChatSession;
import com.cmict.ontology.mapper.OntologyChatSessionMapper;
import com.cmict.ontology.model.OntologyTableRef;
import com.cmict.ontology.service.impl.OntologyChatClientFactory;
import com.cmict.ontology.util.JsonParseUtil;
import com.cmict.ontology.util.OntologyLlmStreamUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 把用户文字 + 上传材料压成补充简报，再按表切片注入 Worker。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OntologySupplementBriefService {

    private static final int RAW_WRAP_LIMIT = 6000;
    private static final int ANALYZE_LIMIT = 4000;
    private static final int PLANNER_LIMIT = 3500;
    private static final int WORKER_LIMIT = 6000;
    private static final int MERGER_LIMIT = 2000;

    private static final String DISTILL_PROMPT = """
            你是本体构建助手。把用户补充文字和上传材料压缩成一份「补充简报」JSON，供后续按表注入 Worker，帮助生成能支撑智能问数和精准 SQL 的本体。
            只输出一个 JSON 对象，不要 Markdown，不要解释。
            {
              "businessBackground":"一句话业务背景",
              "glossary":[{"term":"术语","synonyms":["同义词"],"meaning":"含义","likelyTables":["真实表名"]}],
              "enums":[{"name":"枚举名","values":["A","B"],"meaning":"业务含义","likelyTables":["真实表名"],"likelyColumns":["列名"]}],
              "rules":[{"text":"口径或过滤规则","likelyTables":["真实表名"]}],
              "objectHints":[{"table":"真实表名","name":"对象中文名","definition":"业务定义"}]
            }
            硬性规则：
            1. 不要编造材料里没有的枚举值或表名
            2. likelyTables / objectHints.table 尽量对齐下面给出的真实表名
            3. 丢掉与问数、字段口径、枚举、同义词无关的长篇套话
            4. 对不上表的术语和枚举仍可保留，likelyTables 留空
            """;

    private final IOntologyMaterialService materialService;
    private final IOntologyChatTraceService chatTraceService;
    private final OntologyChatSessionMapper sessionMapper;
    private final SchemaContextService schemaContextService;
    private final OntologyChatClientFactory chatClientFactory;

    public String ensureBrief(String dsId, Long modelId, String userNote) {
        return ensureBrief(dsId, modelId, userNote, null);
    }

    public String ensureBrief(String dsId, Long modelId, String userNote, List<OntologyTableRef> scope) {
        chatTraceService.ensureSession(dsId, modelId);
        List<OntologyBuildMaterial> materials = materialService.listEntities(dsId);
        List<String> tableNames = resolveTableNames(dsId, scope);
        String digest = digestOf(userNote, materials, tableNames);
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session != null
                && digest.equals(session.getMaterialDigest())
                && session.getSupplementBrief() != null) {
            return session.getSupplementBrief();
        }

        String brief;
        if (StrUtil.isBlank(userNote) && materials.isEmpty()) {
            brief = "";
        } else {
            brief = distill(dsId, modelId, userNote, materials, tableNames);
        }

        if (session == null) {
            session = sessionMapper.selectByDsId(dsId);
        }
        if (session != null) {
            session.setUserNote(userNote);
            session.setSupplementBrief(brief);
            session.setMaterialDigest(digest);
            session.setModelId(modelId != null ? modelId : session.getModelId());
            session.setUpdateTime(new Date());
            sessionMapper.updateById(session);
        }
        return brief;
    }

    public String compactForAnalyze(String briefJson) {
        return compactOverview(briefJson, ANALYZE_LIMIT, true);
    }

    public String compactForPlanner(String briefJson) {
        return compactOverview(briefJson, PLANNER_LIMIT, true);
    }

    public String compactForMerger(String briefJson) {
        return compactOverview(briefJson, MERGER_LIMIT, false);
    }

    public String sliceForTables(String briefJson, List<String> tables) {
        if (StrUtil.isBlank(briefJson)) {
            return "";
        }
        JSONObject root = JsonParseUtil.parseObjectOrNull(briefJson);
        if (root == null) {
            return clip(briefJson, WORKER_LIMIT);
        }
        Set<String> tableKeys = normalizeKeys(tables);
        JSONObject out = new JSONObject(true);
        out.set("businessBackground", clip(root.getStr("businessBackground"), 400));

        JSONArray glossary = filterItems(root.getJSONArray("glossary"), tableKeys, List.of("likelyTables", "term", "meaning"));
        JSONArray enums = filterItems(root.getJSONArray("enums"), tableKeys, List.of("likelyTables", "likelyColumns", "name", "values"));
        JSONArray rules = filterItems(root.getJSONArray("rules"), tableKeys, List.of("likelyTables", "text"));
        JSONArray hints = filterObjectHints(root.getJSONArray("objectHints"), tableKeys);

        if (enums.isEmpty()) {
            enums = takeFirst(root.getJSONArray("enums"), 6);
        }
        out.set("glossary", glossary);
        out.set("enums", enums);
        out.set("rules", rules);
        out.set("objectHints", hints);

        JSONArray rawNotes = root.getJSONArray("rawNotes");
        if (rawNotes != null && glossary.isEmpty() && enums.isEmpty() && hints.isEmpty()) {
            out.set("rawNotes", filterRawNotes(rawNotes, tableKeys));
        }
        return clip(JSONUtil.toJsonPrettyStr(out), WORKER_LIMIT);
    }

    private String distill(String dsId, Long modelId, String userNote, List<OntologyBuildMaterial> materials,
                           List<String> tableNames) {
        String raw = buildRawBundle(userNote, materials);
        if (raw.length() <= RAW_WRAP_LIMIT || modelId == null) {
            return wrapWithoutLlm(userNote, materials);
        }
        try {
            String tableLine = clip(String.join(", ", tableNames), 4000);
            String user = "真实表名（本次勾选，用于对齐，不要编造）：\n"
                    + tableLine
                    + "\n\n用户补充与上传材料：\n"
                    + clip(raw, 24000);
            OntologyLlmStreamUtil.StreamResult streamed = chatClientFactory.stream(
                    modelId, true, DISTILL_PROMPT, user, new OntologyLlmStreamUtil.TokenSink() {
                        @Override
                        public void onThinking(String delta) {
                        }

                        @Override
                        public void onContent(String delta) {
                        }
                    });
            JSONObject parsed = JsonParseUtil.parseObjectOrNull(
                    StrUtil.blankToDefault(streamed.getContent(), streamed.getThinking()));
            if (parsed != null) {
                return parsed.toString();
            }
            log.warn("补充简报蒸馏 JSON 无法解析，回退原文包装, dsId={}", dsId);
        } catch (Exception e) {
            log.warn("补充简报蒸馏失败，回退原文包装, dsId={}, err={}", dsId, e.getMessage());
        }
        return wrapWithoutLlm(userNote, materials);
    }

    private String wrapWithoutLlm(String userNote, List<OntologyBuildMaterial> materials) {
        JSONObject root = new JSONObject(true);
        root.set("businessBackground", StrUtil.nullToEmpty(userNote));
        root.set("glossary", new JSONArray());
        root.set("enums", new JSONArray());
        root.set("rules", new JSONArray());
        root.set("objectHints", new JSONArray());
        JSONArray rawNotes = new JSONArray();
        for (OntologyBuildMaterial m : materials) {
            JSONObject item = new JSONObject(true);
            item.set("fileName", m.getFileName());
            item.set("text", clip(m.getExtractedText(), 4000));
            rawNotes.add(item);
        }
        root.set("rawNotes", rawNotes);
        return clip(root.toString(), RAW_WRAP_LIMIT + 2000);
    }

    public String formatFilesForPrompt(String dsId, int maxChars) {
        List<OntologyBuildMaterial> materials = materialService.listEntities(dsId);
        if (materials == null || materials.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int perFile = Math.max(1200, maxChars / Math.max(1, materials.size()));
        for (OntologyBuildMaterial m : materials) {
            sb.append("【文件 ").append(m.getFileName()).append("】\n");
            sb.append(clip(m.getExtractedText(), perFile)).append("\n\n");
        }
        return clip(sb.toString(), maxChars);
    }

    private String compactOverview(String briefJson, int limit, boolean includeEnums) {
        if (StrUtil.isBlank(briefJson)) {
            return "";
        }
        JSONObject root = JsonParseUtil.parseObjectOrNull(briefJson);
        if (root == null) {
            return clip(briefJson, limit);
        }
        JSONObject out = new JSONObject(true);
        out.set("businessBackground", clip(root.getStr("businessBackground"), 600));
        out.set("objectHints", takeFirst(root.getJSONArray("objectHints"), 20));
        out.set("glossary", takeFirst(root.getJSONArray("glossary"), 20));
        if (includeEnums) {
            out.set("enums", takeFirst(root.getJSONArray("enums"), 15));
            out.set("rules", takeFirst(root.getJSONArray("rules"), 15));
        }
        return clip(JSONUtil.toJsonPrettyStr(out), limit);
    }

    private JSONArray filterItems(JSONArray src, Set<String> tableKeys, List<String> textFields) {
        JSONArray out = new JSONArray();
        if (src == null) {
            return out;
        }
        for (int i = 0; i < src.size(); i++) {
            JSONObject item = src.getJSONObject(i);
            if (item == null) {
                continue;
            }
            if (matchesTables(item, tableKeys, textFields)) {
                out.add(item);
            }
        }
        return out;
    }

    private JSONArray filterObjectHints(JSONArray src, Set<String> tableKeys) {
        JSONArray out = new JSONArray();
        if (src == null) {
            return out;
        }
        for (int i = 0; i < src.size(); i++) {
            JSONObject item = src.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String table = StrUtil.nullToEmpty(item.getStr("table")).toLowerCase(Locale.ROOT);
            if (tableKeys.isEmpty() || tableKeys.contains(table) || containsAny(table, tableKeys)) {
                out.add(item);
            }
        }
        return out;
    }

    private JSONArray filterRawNotes(JSONArray src, Set<String> tableKeys) {
        JSONArray out = new JSONArray();
        if (src == null) {
            return out;
        }
        for (int i = 0; i < src.size(); i++) {
            JSONObject item = src.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String text = (StrUtil.nullToEmpty(item.getStr("fileName")) + " " + StrUtil.nullToEmpty(item.getStr("text")))
                    .toLowerCase(Locale.ROOT);
            if (tableKeys.isEmpty() || containsAny(text, tableKeys)) {
                JSONObject copy = new JSONObject(true);
                copy.set("fileName", item.getStr("fileName"));
                copy.set("text", clip(item.getStr("text"), 1800));
                out.add(copy);
            }
        }
        return out;
    }

    private boolean matchesTables(JSONObject item, Set<String> tableKeys, List<String> textFields) {
        if (tableKeys.isEmpty()) {
            return true;
        }
        JSONArray likely = item.getJSONArray("likelyTables");
        if (likely != null) {
            for (int i = 0; i < likely.size(); i++) {
                String t = StrUtil.nullToEmpty(likely.getStr(i)).toLowerCase(Locale.ROOT);
                if (tableKeys.contains(t) || containsAny(t, tableKeys)) {
                    return true;
                }
            }
        }
        JSONArray cols = item.getJSONArray("likelyColumns");
        if (cols != null && !cols.isEmpty() && likely != null && likely.isEmpty()) {
            return true;
        }
        StringBuilder blob = new StringBuilder();
        for (String field : textFields) {
            Object val = item.get(field);
            if (val != null) {
                blob.append(val).append(' ');
            }
        }
        return containsAny(blob.toString().toLowerCase(Locale.ROOT), tableKeys);
    }

    private static JSONArray takeFirst(JSONArray src, int n) {
        JSONArray out = new JSONArray();
        if (src == null) {
            return out;
        }
        for (int i = 0; i < src.size() && i < n; i++) {
            out.add(src.get(i));
        }
        return out;
    }

    private static Set<String> normalizeKeys(List<String> tables) {
        Set<String> keys = new LinkedHashSet<>();
        if (tables == null) {
            return keys;
        }
        for (String t : tables) {
            if (StrUtil.isBlank(t)) {
                continue;
            }
            String lower = t.toLowerCase(Locale.ROOT);
            keys.add(lower);
            int dot = lower.lastIndexOf('.');
            if (dot >= 0 && dot < lower.length() - 1) {
                keys.add(lower.substring(dot + 1));
            }
        }
        return keys;
    }

    private static boolean containsAny(String text, Set<String> keys) {
        if (StrUtil.isBlank(text) || keys.isEmpty()) {
            return false;
        }
        for (String k : keys) {
            if (k.length() >= 2 && text.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private static String buildRawBundle(String userNote, List<OntologyBuildMaterial> materials) {
        StringBuilder sb = new StringBuilder();
        if (StrUtil.isNotBlank(userNote)) {
            sb.append("【用户文字】\n").append(userNote).append("\n\n");
        }
        for (OntologyBuildMaterial m : materials) {
            sb.append("【文件 ").append(m.getFileName()).append("】\n");
            sb.append(StrUtil.nullToEmpty(m.getExtractedText())).append("\n\n");
        }
        return sb.toString();
    }

    private List<String> resolveTableNames(String dsId, List<OntologyTableRef> scope) {
        List<String> names = schemaContextService.listTableNames(dsId, scope);
        if (!names.isEmpty()) {
            return names;
        }
        if (scope == null || scope.isEmpty()) {
            return names;
        }
        List<String> fallback = new ArrayList<>();
        for (OntologyTableRef ref : scope) {
            if (ref != null && StrUtil.isNotBlank(ref.qualifiedName())) {
                fallback.add(ref.qualifiedName());
            }
        }
        return fallback;
    }

    private static String digestOf(String userNote, List<OntologyBuildMaterial> materials, List<String> tableNames) {
        StringBuilder sb = new StringBuilder();
        sb.append(StrUtil.nullToEmpty(userNote)).append('\n');
        for (OntologyBuildMaterial m : materials) {
            sb.append(m.getId()).append('|')
                    .append(m.getFileName()).append('|')
                    .append(m.getFileSize()).append('|')
                    .append(StrUtil.length(m.getExtractedText()))
                    .append('\n');
        }
        sb.append("tables:");
        if (tableNames != null) {
            for (String t : tableNames) {
                sb.append(t).append(',');
            }
        }
        return DigestUtil.md5Hex(sb.toString());
    }

    private static String clip(String text, int max) {
        if (text == null) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, max) + "\n…(已截断)";
    }
}
