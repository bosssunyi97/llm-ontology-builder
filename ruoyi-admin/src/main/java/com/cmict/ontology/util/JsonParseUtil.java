package com.cmict.ontology.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.ontology.model.OntologyTask;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** LLM JSON 解析容错工具 */
@Slf4j
public final class JsonParseUtil {

    private static final Pattern FENCE_PATTERN = Pattern.compile("```(?:json)?\\s*([\\s\\S]*?)```", Pattern.CASE_INSENSITIVE);

    private JsonParseUtil() {
    }

    public static String stripMarkdownFence(String raw) {
        if (StrUtil.isBlank(raw)) {
            return raw;
        }
        String trimmed = raw.trim();
        Matcher matcher = FENCE_PATTERN.matcher(trimmed);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceFirst("^```(?:json)?\\s*", "");
            trimmed = trimmed.replaceFirst("\\s*```$", "");
        }
        return trimmed.trim();
    }

    /** 从混合文本中提取第一个平衡的 JSON 对象 */
    public static String extractJsonObject(String raw) {
        if (StrUtil.isBlank(raw)) {
            return raw;
        }
        String text = stripMarkdownFence(raw);
        int start = text.indexOf('{');
        if (start < 0) {
            return text.trim();
        }
        int depth = 0;
        boolean inString = false;
        boolean escape = false;
        for (int i = start; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inString) {
                if (escape) {
                    escape = false;
                } else if (c == '\\') {
                    escape = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{') {
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0) {
                    return text.substring(start, i + 1);
                }
            }
        }
        return text.substring(start).trim();
    }

    public static JSONObject parseObject(String raw) {
        String json = extractJsonObject(raw);
        try {
            return JSONUtil.parseObj(json);
        } catch (Exception first) {
            // 再试一次：去掉 BOM / 奇怪前缀
            String cleaned = StrUtil.blankToDefault(json, "").replace("\uFEFF", "").trim();
            if (cleaned.startsWith("{")) {
                return JSONUtil.parseObj(cleaned);
            }
            log.warn("parseObject failed, preview={}", preview(raw));
            throw first;
        }
    }

    /** 截断/残缺 JSON 返回 null，供代码合并兜底 */
    public static JSONObject parseObjectOrNull(String raw) {
        if (StrUtil.isBlank(raw)) {
            return null;
        }
        try {
            return parseObject(raw);
        } catch (Exception e) {
            log.warn("parseObjectOrNull failed: {}", e.getMessage());
            return null;
        }
    }

    public static JSONArray parseArray(String raw) {
        String json = stripMarkdownFence(raw);
        return JSONUtil.parseArray(json);
    }

    public static List<OntologyTask> parseTasks(String raw) {
        return parseTasks(raw, null);
    }

    public static List<OntologyTask> parseTasks(String raw, String fallbackText) {
        String source = StrUtil.blankToDefault(raw, "");
        if (StrUtil.isBlank(source) && StrUtil.isNotBlank(fallbackText)) {
            source = fallbackText;
        }
        if (StrUtil.isBlank(source)) {
            throw new IllegalArgumentException("Planner 返回为空，无法解析 tasks");
        }

        Exception last = null;
        // 1) 对象 {tasks:[...]}
        try {
            JSONObject root = parseObject(source);
            JSONArray tasksArr = root.getJSONArray("tasks");
            if (tasksArr == null) {
                tasksArr = root.getJSONArray("taskList");
            }
            if (tasksArr != null) {
                return toTasks(tasksArr);
            }
        } catch (Exception e) {
            last = e;
        }

        // 2) 根数组 [{...}]
        try {
            String text = stripMarkdownFence(source).trim();
            int idx = text.indexOf('[');
            if (idx >= 0) {
                JSONArray arr = JSONUtil.parseArray(text.substring(idx));
                return toTasks(arr);
            }
        } catch (Exception e) {
            last = e;
        }

        // 3) fallback 文本再试
        if (StrUtil.isNotBlank(fallbackText) && !fallbackText.equals(raw)) {
            return parseTasks(fallbackText, null);
        }

        log.error("parseTasks failed, preview={}", preview(source));
        if (last != null) {
            throw new IllegalArgumentException("Planner JSON 解析失败: " + last.getMessage() + "；预览: " + preview(source), last);
        }
        throw new IllegalArgumentException("Planner 未返回 tasks，预览: " + preview(source));
    }

    private static List<OntologyTask> toTasks(JSONArray tasksArr) {
        List<OntologyTask> tasks = new ArrayList<>();
        for (int i = 0; i < tasksArr.size(); i++) {
            JSONObject item = tasksArr.getJSONObject(i);
            OntologyTask task = new OntologyTask();
            task.setTaskId(StrUtil.blankToDefault(item.getStr("taskId"), "task_" + (i + 1)));
            task.setTitle(StrUtil.blankToDefault(item.getStr("title"), "任务" + (i + 1)));
            task.setDomainHint(item.getStr("domainHint"));
            String description = item.getStr("description");
            if (StrUtil.isBlank(description)) {
                description = item.getStr("goal");
            }
            task.setDescription(description);
            JSONArray tables = item.getJSONArray("tables");
            if (tables == null) {
                tables = item.getJSONArray("tableNames");
            }
            if (tables != null) {
                List<String> tableNames = new ArrayList<>();
                for (int j = 0; j < tables.size(); j++) {
                    tableNames.add(tables.getStr(j));
                }
                task.setTables(tableNames);
            }
            tasks.add(task);
        }
        if (tasks.isEmpty()) {
            throw new IllegalArgumentException("Planner 返回的 tasks 为空");
        }
        return tasks;
    }

    private static String preview(String raw) {
        if (raw == null) {
            return "null";
        }
        String t = raw.replace("\n", "\\n");
        return t.length() > 240 ? t.substring(0, 240) + "..." : t;
    }
}
