package com.cmict.ontology.app.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.ontology.entity.OntologyMacro;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** 只读 SQL 安全检查，校验通过后再交给指标平台 SqlExecutingService */
public final class OntologySqlGuard {

    private static final Pattern FORBIDDEN = Pattern.compile(
            "(?i)\\b(insert|update|delete|merge|drop|alter|create|truncate|grant|revoke|call|exec|execute)\\b"
                    + "|(?i)\\breplace\\s+into\\b"
                    + "|(?i)\\b(load\\s+data|load_file|into\\s+outfile|into\\s+dumpfile)\\b"
                    + "|(?i)\\b(set\\s+global|lock\\s+tables|unlock\\s+tables)\\b"
                    + "|(?i)\\b(sleep|benchmark)\\s*\\("
    );

    private OntologySqlGuard() {
    }

    public static String clean(String sql) {
        if (StrUtil.isBlank(sql)) {
            throw new ParamErrorException("SQL 不能为空");
        }
        String cleaned = sql.trim();
        if (cleaned.endsWith(";")) {
            cleaned = cleaned.substring(0, cleaned.length() - 1).trim();
        }
        if (cleaned.contains(";")) {
            throw new ParamErrorException("仅允许单条查询语句");
        }
        if (FORBIDDEN.matcher(cleaned).find()) {
            throw new ParamErrorException("仅允许 SELECT / WITH 查询，禁止写操作与危险函数");
        }
        return cleaned;
    }

    public static void assertSelect(String sql) {
        try {
            Statement statement = CCJSqlParserUtil.parse(sql);
            if (!(statement instanceof Select)) {
                throw new ParamErrorException("仅支持使用 SELECT 语句");
            }
            List<String> tables = new TablesNamesFinder().getTableList(statement);
            if (tables == null || tables.isEmpty()) {
                throw new ParamErrorException("SQL 未解析到数据表");
            }
        } catch (ParamErrorException e) {
            throw e;
        } catch (Exception e) {
            throw new ParamErrorException("SQL 解析失败：" + e.getMessage());
        }
    }

    public static void assertTablesAllowed(String sql, OntologyMacro macro, Iterable<String> objectJsons) {
        Set<String> allowed = collectAllowedTables(macro, objectJsons);
        assertTablesIn(sql, allowed);
    }

    public static void assertTablesAllowed(String sql, OntologyMacro macro) {
        assertTablesIn(sql, collectAllowedTables(macro));
    }

    private static void assertTablesIn(String sql, Set<String> allowed) {
        try {
            Statement statement = CCJSqlParserUtil.parse(sql);
            List<String> tables = new TablesNamesFinder().getTableList(statement);
            for (String table : tables) {
                if (!allowed.contains(normalizeTable(table))) {
                    throw new ParamErrorException("表不在该已发布本体范围内：" + table);
                }
            }
        } catch (ParamErrorException e) {
            throw e;
        } catch (Exception e) {
            throw new ParamErrorException("SQL 解析失败：" + e.getMessage());
        }
    }

    public static String wrapLimit(String sql, int maxRows) {
        return "SELECT * FROM (\n" + sql + "\n) __ontology_app_q LIMIT " + maxRows;
    }

    public static Set<String> collectAllowedTables(OntologyMacro macro) {
        Set<String> tables = new LinkedHashSet<>();
        if (macro == null || StrUtil.isBlank(macro.getOntologyJson())) {
            return tables;
        }
        JSONObject root = JSONUtil.parseObj(macro.getOntologyJson());
        collectFromArray(tables, root.getJSONArray("objects"), "table");
        JSONArray relations = root.getJSONArray("relations");
        if (relations != null) {
            for (int i = 0; i < relations.size(); i++) {
                JSONObject rel = relations.getJSONObject(i);
                if (rel == null) {
                    continue;
                }
                JSONObject grounding = rel.getJSONObject("grounding");
                if (grounding == null) {
                    continue;
                }
                addTable(tables, tableOf(grounding.getJSONObject("source")));
                addTable(tables, tableOf(grounding.getJSONObject("target")));
            }
        }
        return tables;
    }

    public static Set<String> collectAllowedTables(OntologyMacro macro, Iterable<String> objectJsons) {
        Set<String> tables = collectAllowedTables(macro);
        if (objectJsons == null) {
            return tables;
        }
        for (String json : objectJsons) {
            addFromObjectDoc(tables, json);
        }
        return tables;
    }

    private static void addFromObjectDoc(Set<String> tables, String json) {
        if (StrUtil.isBlank(json)) {
            return;
        }
        JSONObject doc = JSONUtil.parseObj(json);
        JSONObject object = doc.getJSONObject("object");
        if (object == null) {
            object = doc;
        }
        JSONObject grounding = object.getJSONObject("grounding");
        if (grounding != null) {
            addTable(tables, grounding.getStr("primaryTable"));
        }
        addTable(tables, object.getStr("table"));
        JSONArray properties = object.getJSONArray("properties");
        if (properties != null) {
            for (int i = 0; i < properties.size(); i++) {
                JSONObject prop = properties.getJSONObject(i);
                if (prop == null) {
                    continue;
                }
                JSONObject physical = prop.getJSONObject("physical");
                if (physical != null) {
                    addTable(tables, physical.getStr("table"));
                }
            }
        }
    }

    private static void collectFromArray(Set<String> tables, JSONArray array, String field) {
        if (array == null) {
            return;
        }
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item != null) {
                addTable(tables, item.getStr(field));
            }
        }
    }

    private static String tableOf(JSONObject node) {
        return node == null ? null : node.getStr("table");
    }

    private static void addTable(Set<String> tables, String table) {
        String normalized = normalizeTable(table);
        if (StrUtil.isNotBlank(normalized)) {
            tables.add(normalized);
        }
    }

    private static String normalizeTable(String table) {
        if (StrUtil.isBlank(table)) {
            return "";
        }
        String value = table.trim().replace("`", "").replace("\"", "");
        int dot = value.lastIndexOf('.');
        if (dot >= 0) {
            value = value.substring(dot + 1);
        }
        return value.toLowerCase(Locale.ROOT);
    }
}
