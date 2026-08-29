package com.cmict.ontology.service;

import cn.hutool.core.util.StrUtil;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.entity.DataSourceObject;
import com.cmict.dbapi.entity.DataSourceObjectProperty;
import com.cmict.dbapi.mapper.DataSourceObjectPropertyMapper;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.core.util.cipher.Sm4Util;
import com.cmict.ontology.model.OntologyTableRef;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pull a few sample rows and infer enum values from the business DB.
 * User-supplied enumValues are never overwritten.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OntologyTableProfileService {

    public static final int SAMPLE_ROWS = 8;
    private static final int MAX_ENUM_VALUES = 20;
    private static final int MAX_ENUM_COLS_PER_TABLE = 8;
    private static final int QUERY_TIMEOUT_SEC = 8;
    private static final int ANALYZE_TABLE_CAP = 16;
    private static final int CELL_LIMIT = 48;

    private static final Set<String> SKIP_TYPES = Set.of(
            "text", "tinytext", "mediumtext", "longtext", "clob", "blob", "nclob",
            "json", "jsonb", "xml", "bytea", "binary", "varbinary",
            "date", "time", "datetime", "timestamp", "timestamptz",
            "float", "double", "decimal", "numeric", "real", "money"
    );

    private final IDataSourceService dataSourceService;
    private final SchemaContextService schemaContextService;
    private final DataSourceObjectPropertyMapper propertyMapper;

    public String profileForAnalyze(String dsId, List<OntologyTableRef> scope) {
        return profile(dsId, schemaContextService.listObjects(dsId, scope), true, ANALYZE_TABLE_CAP, 12_000);
    }

    public String profileForTables(String dsId, List<String> tableNames) {
        List<DataSourceObject> objects = new ArrayList<>();
        if (tableNames != null) {
            for (String name : tableNames) {
                DataSourceObject obj = schemaContextService.findObjectByTable(dsId, name);
                if (obj != null) {
                    objects.add(obj);
                }
            }
        }
        return profile(dsId, objects, true, 12, 10_000);
    }

    public String profileForTable(String dsId, String tableName) {
        DataSourceObject obj = schemaContextService.findObjectByTable(dsId, tableName);
        if (obj == null) {
            return "";
        }
        return profile(dsId, List.of(obj), true, 1, 8_000);
    }

    private String profile(String dsId, List<DataSourceObject> objects, boolean includeSamples,
                           int tableCap, int charCap) {
        if (objects == null || objects.isEmpty()) {
            return "";
        }
        DataSource ds = dataSourceService.getById(dsId);
        if (ds == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("# 样例数据与推断枚举\n");
        sb.append("说明：样例来自业务库抽样（最多 ").append(SAMPLE_ROWS).append(" 行）。");
        sb.append("enum= 为用户补充；inferredEnum= 为库中去重结果，供写入 valueMapping。\n\n");
        int used = 0;
        try (Connection conn = openConnection(ds)) {
            for (DataSourceObject obj : objects) {
                if (used >= tableCap) {
                    sb.append("...(其余表省略抽样)\n");
                    break;
                }
                String block = profileOne(conn, ds, dsId, obj, includeSamples);
                if (StrUtil.isBlank(block)) {
                    continue;
                }
                if (sb.length() + block.length() > charCap) {
                    sb.append("...(上下文已满，其余表省略抽样)\n");
                    break;
                }
                sb.append(block);
                used++;
            }
        } catch (Exception e) {
            log.warn("table profile failed dsId={}, err={}", dsId, e.getMessage());
            return "";
        }
        return sb.toString();
    }

    private String profileOne(Connection conn, DataSource ds, String dsId, DataSourceObject obj, boolean includeSamples) {
        List<DataSourceObjectProperty> cols = schemaContextService.listColumnsForTable(dsId, obj.getTableName());
        if (cols.isEmpty()) {
            return "";
        }
        String qualified = qualify(ds.getDbType(), obj.getTableSchema(), obj.getTableName());
        if (qualified == null) {
            return "";
        }
        List<Map<String, String>> rows = includeSamples ? sampleRows(conn, qualified, cols) : List.of();
        Map<String, List<String>> inferred = inferEnums(conn, qualified, cols, rows);

        persistInferred(cols, inferred);

        StringBuilder sb = new StringBuilder();
        sb.append("## TABLE: ");
        if (StrUtil.isNotBlank(obj.getTableSchema())) {
            sb.append(obj.getTableSchema()).append(".");
        }
        sb.append(obj.getTableName()).append("\n");
        for (DataSourceObjectProperty col : cols) {
            if (StrUtil.isNotBlank(col.getEnumValues())) {
                sb.append("- enum ").append(col.getColumnName()).append(": ").append(clip(col.getEnumValues(), 400)).append("\n");
            } else if (inferred.containsKey(col.getColumnName())) {
                sb.append("- inferredEnum ").append(col.getColumnName()).append(": ")
                        .append(String.join(",", inferred.get(col.getColumnName()))).append("\n");
            }
        }
        if (!rows.isEmpty()) {
            sb.append("sampleRows:\n");
            int i = 1;
            for (Map<String, String> row : rows) {
                sb.append("  ").append(i++).append(") ");
                boolean first = true;
                int shown = 0;
                for (DataSourceObjectProperty col : cols) {
                    if (shown >= 18) {
                        sb.append(" ...");
                        break;
                    }
                    String val = row.get(col.getColumnName());
                    if (val == null) {
                        continue;
                    }
                    if (!first) {
                        sb.append(" | ");
                    }
                    first = false;
                    sb.append(col.getColumnName()).append("=").append(val);
                    shown++;
                }
                sb.append("\n");
            }
        }
        sb.append("\n");
        return sb.toString();
    }

    private void persistInferred(List<DataSourceObjectProperty> cols, Map<String, List<String>> inferred) {
        Date now = new Date();
        for (DataSourceObjectProperty col : cols) {
            if (StrUtil.isNotBlank(col.getEnumValues())) {
                continue;
            }
            List<String> values = inferred.get(col.getColumnName());
            if (values == null || values.size() < 2) {
                continue;
            }
            col.setEnumValues(String.join(",", values));
            col.setUpdateTime(now);
            propertyMapper.updateById(col);
        }
    }

    private Map<String, List<String>> inferEnums(Connection conn, String qualified,
                                                 List<DataSourceObjectProperty> cols,
                                                 List<Map<String, String>> rows) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        int queried = 0;
        for (DataSourceObjectProperty col : cols) {
            if (queried >= MAX_ENUM_COLS_PER_TABLE) {
                break;
            }
            if (StrUtil.isNotBlank(col.getEnumValues())) {
                continue;
            }
            if (!isEnumCandidate(col, rows)) {
                continue;
            }
            String ident = quote(col.getColumnName(), guessDameng(qualified));
            if (ident == null) {
                continue;
            }
            List<String> values = distinctValues(conn, qualified, ident);
            queried++;
            if (values.size() >= 2 && values.size() <= MAX_ENUM_VALUES) {
                out.put(col.getColumnName(), values);
            }
        }
        return out;
    }

    private boolean isEnumCandidate(DataSourceObjectProperty col, List<Map<String, String>> rows) {
        if (Integer.valueOf(1).equals(col.getIsPk())) {
            return false;
        }
        String type = StrUtil.blankToDefault(col.getDataType(), "").toLowerCase(Locale.ROOT);
        for (String skip : SKIP_TYPES) {
            if (type.contains(skip)) {
                return false;
            }
        }
        String name = StrUtil.blankToDefault(col.getColumnName(), "").toLowerCase(Locale.ROOT);
        String comment = (StrUtil.nullToEmpty(col.getColumnComment()) + " " + StrUtil.nullToEmpty(col.getDescription()))
                .toLowerCase(Locale.ROOT);
        if (name.matches(".*(id|uuid|guid|url|path|token|secret|password|content|remark|desc|title|name|json|xml).*")
                && !name.matches(".*(status|state|type|kind|flag|level|class|sex|gender|deleted|enable|disabled).*")) {
            return false;
        }
        boolean named = name.matches(".*(status|state|type|kind|flag|level|class|sex|gender|deleted|enable|disabled|code).*")
                || comment.contains("枚举") || comment.contains("状态") || comment.contains("类型") || comment.contains("是否");
        boolean shortType = type.contains("char") || type.contains("enum") || type.contains("bool")
                || type.equals("tinyint") || type.equals("smallint") || type.equals("bit") || type.equals("int");
        if (named && shortType) {
            return true;
        }
        if (!shortType || rows.isEmpty()) {
            return false;
        }
        List<String> distinct = new ArrayList<>();
        for (Map<String, String> row : rows) {
            String val = row.get(col.getColumnName());
            if (StrUtil.isBlank(val) || "-".equals(val)) {
                continue;
            }
            if (!distinct.contains(val)) {
                distinct.add(val);
            }
        }
        return distinct.size() >= 2 && distinct.size() <= 8 && distinct.size() < rows.size();
    }

    private List<Map<String, String>> sampleRows(Connection conn, String qualified, List<DataSourceObjectProperty> cols) {
        List<Map<String, String>> rows = new ArrayList<>();
        String sql = "SELECT * FROM " + qualified + " LIMIT " + SAMPLE_ROWS;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setQueryTimeout(QUERY_TIMEOUT_SEC);
            ps.setMaxRows(SAMPLE_ROWS);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                Map<String, String> colByLower = new LinkedHashMap<>();
                for (DataSourceObjectProperty col : cols) {
                    colByLower.put(col.getColumnName().toLowerCase(Locale.ROOT), col.getColumnName());
                }
                while (rs.next() && rows.size() < SAMPLE_ROWS) {
                    Map<String, String> row = new LinkedHashMap<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        String label = meta.getColumnLabel(i);
                        String key = colByLower.getOrDefault(label.toLowerCase(Locale.ROOT), label);
                        Object raw = rs.getObject(i);
                        row.put(key, formatCell(raw));
                    }
                    rows.add(row);
                }
            }
        } catch (Exception e) {
            log.debug("sample rows failed table={}, err={}", qualified, e.getMessage());
        }
        return rows;
    }

    private List<String> distinctValues(Connection conn, String qualified, String quotedCol) {
        List<String> values = new ArrayList<>();
        String sql = "SELECT DISTINCT " + quotedCol + " FROM " + qualified
                + " WHERE " + quotedCol + " IS NOT NULL LIMIT " + (MAX_ENUM_VALUES + 5);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setQueryTimeout(QUERY_TIMEOUT_SEC);
            ps.setMaxRows(MAX_ENUM_VALUES + 5);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String val = formatCell(rs.getObject(1));
                    if (StrUtil.isBlank(val) || "-".equals(val) || values.contains(val)) {
                        continue;
                    }
                    values.add(val);
                    if (values.size() > MAX_ENUM_VALUES) {
                        return List.of();
                    }
                }
            }
        } catch (Exception e) {
            log.debug("distinct failed col={}, err={}", quotedCol, e.getMessage());
            return List.of();
        }
        return values;
    }

    private Connection openConnection(DataSource ds) throws Exception {
        String username;
        String password;
        try {
            username = Sm4Util.decode(ds.getUsername());
            password = Sm4Util.decode(ds.getPassword());
        } catch (Exception e) {
            username = ds.getUsername();
            password = ds.getPassword();
        }
        if (StrUtil.isNotBlank(ds.getDriverClass())) {
            try {
                Class.forName(ds.getDriverClass());
            } catch (ClassNotFoundException ignored) {
            }
        }
        return DriverManager.getConnection(ds.getJdbcUrl(), username, password);
    }

    private String qualify(String dbType, String schema, String table) {
        boolean dameng = isDameng(dbType);
        String t = quote(table, dameng);
        if (t == null) {
            return null;
        }
        if (StrUtil.isBlank(schema)) {
            return t;
        }
        String s = quote(schema, dameng);
        return s == null ? t : s + "." + t;
    }

    private String quote(String ident, boolean dameng) {
        if (!isSafeIdent(ident)) {
            return null;
        }
        if (dameng) {
            return "\"" + ident + "\"";
        }
        return "`" + ident + "`";
    }

    private boolean guessDameng(String qualified) {
        return qualified != null && qualified.contains("\"");
    }

    private boolean isDameng(String dbType) {
        String t = StrUtil.blankToDefault(dbType, "").toLowerCase(Locale.ROOT);
        return t.contains("dm") || t.contains("dameng");
    }

    private boolean isSafeIdent(String ident) {
        return ident != null && ident.matches("[A-Za-z0-9_$#]+");
    }

    private String formatCell(Object raw) {
        if (raw == null) {
            return "-";
        }
        if (raw instanceof byte[]) {
            return "<bin>";
        }
        String text = String.valueOf(raw).replace('\n', ' ').replace('\r', ' ').trim();
        if (text.length() > CELL_LIMIT) {
            return text.substring(0, CELL_LIMIT) + "…";
        }
        return text;
    }

    private String clip(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }
}
