package com.cmict.ontology.app.support;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.ontology.entity.OntologyMacro;

import java.util.LinkedHashMap;
import java.util.Map;

/** 从已发布宏观 JSON 确定性渲染给 Agent 的说明书，不调 LLM */
public final class OntologyMacroMarkdownRenderer {

    private OntologyMacroMarkdownRenderer() {
    }

    public static String render(OntologyMacro macro, String dsName) {
        JSONObject root = JSONUtil.parseObj(macro.getOntologyJson());
        JSONObject metadata = root.getJSONObject("metadata");
        String name = firstNonBlank(macro.getOntologyName(), metadata == null ? null : metadata.getStr("name"), "未命名本体");
        String version = firstNonBlank(macro.getOntologyVersion(), root.getStr("ontologyVersion"), "1.0");
        String desc = metadata == null ? "" : StrUtil.blankToDefault(metadata.getStr("description"), "");

        Map<String, String> domainNames = new LinkedHashMap<>();
        JSONArray domains = root.getJSONArray("domains");
        if (domains != null) {
            for (int i = 0; i < domains.size(); i++) {
                JSONObject d = domains.getJSONObject(i);
                if (d != null && StrUtil.isNotBlank(d.getStr("id"))) {
                    domainNames.put(d.getStr("id"), StrUtil.blankToDefault(d.getStr("name"), d.getStr("id")));
                }
            }
        }

        StringBuilder md = new StringBuilder();
        md.append("# ").append(name).append("\n\n");
        md.append("- 数据源：").append(StrUtil.blankToDefault(dsName, macro.getDsId())).append("（dsId=`").append(macro.getDsId()).append("`）\n");
        md.append("- 版本：").append(version).append("\n");
        md.append("- 发布时间：").append(macro.getPublishTime() == null ? "-" : DateUtil.formatDateTime(macro.getPublishTime())).append("\n");
        if (StrUtil.isNotBlank(desc)) {
            md.append("- 简介：").append(desc).append("\n");
        }
        md.append("\n本文件只描述宏观对象，**不含字段明细**。写 SQL 前必须先调用 `get_objects`。\n");

        md.append("\n## 业务域\n\n");
        if (domains == null || domains.isEmpty()) {
            md.append("（无）\n");
        } else {
            for (int i = 0; i < domains.size(); i++) {
                JSONObject d = domains.getJSONObject(i);
                if (d == null) {
                    continue;
                }
                md.append("- `").append(d.getStr("id")).append("` ").append(d.getStr("name"));
                if (StrUtil.isNotBlank(d.getStr("description"))) {
                    md.append("：").append(d.getStr("description"));
                }
                md.append("\n");
            }
        }

        md.append("\n## 对象清单\n\n");
        md.append("| objectId | 中文名 | 物理表 | 业务域 | 说明 |\n");
        md.append("|---|---|---|---|---|\n");
        JSONArray objects = root.getJSONArray("objects");
        if (objects != null) {
            for (int i = 0; i < objects.size(); i++) {
                JSONObject o = objects.getJSONObject(i);
                if (o == null) {
                    continue;
                }
                md.append("| `").append(cell(o.getStr("id"))).append("` | ")
                        .append(cell(o.getStr("name"))).append(" | `")
                        .append(cell(o.getStr("table"))).append("` | ")
                        .append(cell(domainNames.getOrDefault(o.getStr("domainId"), o.getStr("domainId")))).append(" | ")
                        .append(cell(o.getStr("description"))).append(" |\n");
            }
        }

        md.append("\n## 关系\n\n");
        JSONArray relations = root.getJSONArray("relations");
        if (relations == null || relations.isEmpty()) {
            md.append("（无）\n");
        } else {
            for (int i = 0; i < relations.size(); i++) {
                JSONObject r = relations.getJSONObject(i);
                if (r == null) {
                    continue;
                }
                JSONObject source = r.getJSONObject("source");
                JSONObject target = r.getJSONObject("target");
                String from = source == null ? "?" : source.getStr("objectId");
                String to = target == null ? "?" : target.getStr("objectId");
                md.append("- `").append(from).append("` → `").append(to).append("` ")
                        .append(StrUtil.blankToDefault(r.getStr("name"), ""))
                        .append("（").append(StrUtil.blankToDefault(r.getStr("cardinality"), "?")).append("）");
                JSONObject grounding = r.getJSONObject("grounding");
                if (grounding != null) {
                    md.append("；关联：").append(StrUtil.blankToDefault(grounding.getStr("type"), ""));
                    JSONObject gs = grounding.getJSONObject("source");
                    JSONObject gt = grounding.getJSONObject("target");
                    if (gs != null && gt != null) {
                        md.append(" `").append(gs.getStr("table")).append(".").append(gs.getStr("column"))
                                .append("` = `").append(gt.getStr("table")).append(".").append(gt.getStr("column")).append("`");
                    }
                }
                md.append("\n");
            }
        }

        md.append("\n## 行动类\n\n");
        JSONArray actions = root.getJSONArray("actions");
        if (actions == null || actions.isEmpty()) {
            md.append("（无）\n");
        } else {
            for (int i = 0; i < actions.size(); i++) {
                JSONObject a = actions.getJSONObject(i);
                if (a == null) {
                    continue;
                }
                md.append("- `").append(a.getStr("id")).append("` ").append(a.getStr("name"));
                if (StrUtil.isNotBlank(a.getStr("description"))) {
                    md.append("：").append(a.getStr("description"));
                }
                md.append("\n");
            }
        }
        return md.toString();
    }

    private static String cell(String value) {
        if (StrUtil.isBlank(value)) {
            return "-";
        }
        return value.replace("|", "/").replace("\n", " ");
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        return "";
    }
}
