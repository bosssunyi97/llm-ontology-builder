package com.cmict.dbapi.util;

import cn.hutool.core.util.StrUtil;
import lombok.Data;
import lombok.experimental.Accessors;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * JDBC DatabaseMetaData 元数据抽取，兼容 MySQL 8 与达梦 8。
 */
public final class SchemaMetaIntrospector {

    private static final Set<String> SYSTEM_SCHEMAS = Set.of(
            "information_schema", "mysql", "performance_schema", "sys",
            "SYS", "SYSTEM", "CTISYS", "SYSDBA", "SYSSSO", "SYSAUDITOR", "SYSGIS"
    );

    private SchemaMetaIntrospector() {
    }

    @Data
    @Accessors(chain = true)
    public static class TableMeta {
        private String tableSchema;
        private String tableName;
        private String resourceName;
        /** 物理表 COMMENT */
        private String tableComment;
        private List<ColumnMeta> columns = new ArrayList<>();
    }

    @Data
    @Accessors(chain = true)
    public static class ColumnMeta {
        private String columnName;
        private String dataType;
        private String columnComment;
        private Integer ordinalPosition;
        private boolean primaryKey;
        private boolean nullable;
    }

    @Data
    @Accessors(chain = true)
    public static class NamespaceMeta {
        private String name;
        private boolean current;
    }

    /** 列出表并加载全部字段（兼容旧调用） */
    public static List<TableMeta> introspect(Connection conn, String dbType, String username) throws SQLException {
        List<TableMeta> tables = listTables(conn, dbType, username, null);
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        String catalog = dameng ? null : conn.getCatalog();
        for (TableMeta table : tables) {
            table.setColumns(loadColumns(metaData, catalog, table.getTableSchema(), table.getTableName()));
        }
        return tables;
    }

    public static List<TableMeta> listTables(Connection conn, String dbType, String username) throws SQLException {
        return listTables(conn, dbType, username, null);
    }

    /**
     * 仅列出表（不含字段）。namespaces 为空时只扫当前连接库/模式。
     */
    public static List<TableMeta> listTables(Connection conn, String dbType, String username,
                                             Collection<String> namespaces) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        List<String> targets = resolveTargetNamespaces(conn, dbType, username, namespaces);
        List<TableMeta> tables = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String ns : targets) {
            Map<String, String> commentMap = dameng
                    ? loadDamengTableComments(conn, ns)
                    : loadMysqlTableComments(conn, ns);
            String catalog = dameng ? null : ns;
            String schemaPattern = dameng ? ns : null;
            try (ResultSet rs = metaData.getTables(catalog, schemaPattern, "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableSchema = rs.getString("TABLE_SCHEM");
                    if (StrUtil.isBlank(tableSchema)) {
                        tableSchema = rs.getString("TABLE_CAT");
                    }
                    if (StrUtil.isBlank(tableSchema)) {
                        tableSchema = ns;
                    }
                    String tableName = rs.getString("TABLE_NAME");
                    if (StrUtil.isBlank(tableName) || isSystemSchema(tableSchema)) {
                        continue;
                    }
                    String key = buildObjectKey(tableSchema, tableName);
                    if (!seen.add(key)) {
                        continue;
                    }
                    String remarks = rs.getString("REMARKS");
                    String tableComment = StrUtil.blankToDefault(commentMap.get(tableName), remarks);
                    tables.add(new TableMeta()
                            .setTableSchema(tableSchema)
                            .setTableName(tableName)
                            .setResourceName(buildResourceName(tableSchema, tableName))
                            .setTableComment(StrUtil.nullToDefault(tableComment, null)));
                }
            }
        }
        return tables;
    }

    public static List<NamespaceMeta> listNamespaces(Connection conn, String dbType, String username) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        String current = currentNamespace(conn, dbType, username);
        LinkedHashSet<String> names = new LinkedHashSet<>();
        if (dameng) {
            try (ResultSet rs = metaData.getSchemas()) {
                while (rs.next()) {
                    addNamespace(names, rs.getString("TABLE_SCHEM"));
                }
            } catch (SQLException ex) {
                loadDamengOwners(conn, names);
            }
            if (names.isEmpty()) {
                loadDamengOwners(conn, names);
            }
        } else {
            try (ResultSet rs = metaData.getCatalogs()) {
                while (rs.next()) {
                    addNamespace(names, rs.getString("TABLE_CAT"));
                }
            }
        }
        if (StrUtil.isNotBlank(current)) {
            names.add(current);
        }
        List<NamespaceMeta> out = new ArrayList<>();
        for (String name : names) {
            out.add(new NamespaceMeta().setName(name).setCurrent(name.equalsIgnoreCase(current)));
        }
        out.sort((a, b) -> {
            if (a.isCurrent() != b.isCurrent()) {
                return a.isCurrent() ? -1 : 1;
            }
            return a.getName().compareToIgnoreCase(b.getName());
        });
        return out;
    }

    public static String currentNamespace(Connection conn, String dbType, String username) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        if (isDameng(dbType, metaData)) {
            return resolveDamengSchema(conn, username);
        }
        String catalog = conn.getCatalog();
        if (StrUtil.isNotBlank(catalog)) {
            return catalog;
        }
        try (ResultSet rs = conn.createStatement().executeQuery("SELECT DATABASE()")) {
            if (rs.next()) {
                return rs.getString(1);
            }
        } catch (SQLException ignored) {
        }
        return null;
    }

    public static String namespaceLabel(String dbType) {
        return isDamengType(dbType) ? "模式" : "数据库";
    }

    /** 为单表加载字段 */
    public static void fillColumns(Connection conn, String dbType, TableMeta table) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        String catalog = dameng ? null : table.getTableSchema();
        if (!dameng && StrUtil.isBlank(catalog)) {
            catalog = conn.getCatalog();
        }
        table.setColumns(loadColumns(metaData, catalog, table.getTableSchema(), table.getTableName()));
    }

    private static List<String> resolveTargetNamespaces(Connection conn, String dbType, String username,
                                                        Collection<String> namespaces) throws SQLException {
        List<String> targets = new ArrayList<>();
        if (namespaces != null) {
            for (String ns : namespaces) {
                if (StrUtil.isNotBlank(ns) && !isSystemSchema(ns)) {
                    targets.add(ns.trim());
                }
            }
        }
        if (!targets.isEmpty()) {
            return targets;
        }
        String current = currentNamespace(conn, dbType, username);
        if (StrUtil.isNotBlank(current)) {
            targets.add(current);
        }
        return targets;
    }

    private static void addNamespace(Set<String> names, String raw) {
        if (StrUtil.isBlank(raw) || isSystemSchema(raw)) {
            return;
        }
        names.add(raw.trim());
    }

    private static void loadDamengOwners(Connection conn, Set<String> names) {
        try (ResultSet rs = conn.createStatement().executeQuery("SELECT DISTINCT OWNER FROM ALL_TABLES")) {
            while (rs.next()) {
                addNamespace(names, rs.getString(1));
            }
        } catch (SQLException ignored) {
        }
    }

    private static Map<String, String> loadMysqlTableComments(Connection conn, String catalog) throws SQLException {
        Map<String, String> map = new HashMap<>();
        String schema = StrUtil.blankToDefault(catalog, null);
        if (schema == null) {
            try (ResultSet rs = conn.createStatement().executeQuery("SELECT DATABASE()")) {
                if (rs.next()) {
                    schema = rs.getString(1);
                }
            }
        }
        if (StrUtil.isBlank(schema)) {
            return map;
        }
        String sql = "SELECT TABLE_NAME, TABLE_COMMENT FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = ? AND TABLE_TYPE = 'BASE TABLE'";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, schema);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME");
                    String comment = rs.getString("TABLE_COMMENT");
                    if (StrUtil.isNotBlank(name) && StrUtil.isNotBlank(comment)) {
                        map.put(name, comment);
                    }
                }
            }
        }
        return map;
    }

    private static Map<String, String> loadDamengTableComments(Connection conn, String schema) throws SQLException {
        Map<String, String> map = new HashMap<>();
        String sql;
        if (StrUtil.isNotBlank(schema)) {
            sql = "SELECT TABLE_NAME, COMMENTS FROM ALL_TAB_COMMENTS WHERE OWNER = ? AND TABLE_TYPE = 'TABLE'";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, schema.toUpperCase(Locale.ROOT));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        putComment(map, rs.getString(1), rs.getString(2));
                    }
                }
            } catch (SQLException ex) {
                try (ResultSet rs = conn.createStatement().executeQuery(
                        "SELECT TABLE_NAME, COMMENTS FROM USER_TAB_COMMENTS WHERE TABLE_TYPE = 'TABLE'")) {
                    while (rs.next()) {
                        putComment(map, rs.getString(1), rs.getString(2));
                    }
                }
            }
        } else {
            try (ResultSet rs = conn.createStatement().executeQuery(
                    "SELECT TABLE_NAME, COMMENTS FROM USER_TAB_COMMENTS WHERE TABLE_TYPE = 'TABLE'")) {
                while (rs.next()) {
                    putComment(map, rs.getString(1), rs.getString(2));
                }
            }
        }
        return map;
    }

    private static void putComment(Map<String, String> map, String name, String comment) {
        if (StrUtil.isNotBlank(name) && StrUtil.isNotBlank(comment)) {
            map.put(name, comment);
        }
    }

    private static List<ColumnMeta> loadColumns(DatabaseMetaData metaData, String catalog,
                                                String tableSchema, String tableName) throws SQLException {
        Set<String> primaryKeys = loadPrimaryKeys(metaData, catalog, tableSchema, tableName);
        List<ColumnMeta> columns = new ArrayList<>();
        try (ResultSet rs = metaData.getColumns(catalog, tableSchema, tableName, "%")) {
            while (rs.next()) {
                String columnName = rs.getString("COLUMN_NAME");
                columns.add(new ColumnMeta()
                        .setColumnName(columnName)
                        .setDataType(rs.getString("TYPE_NAME"))
                        .setColumnComment(rs.getString("REMARKS"))
                        .setOrdinalPosition(rs.getInt("ORDINAL_POSITION"))
                        .setPrimaryKey(primaryKeys.contains(columnName))
                        .setNullable(rs.getInt("NULLABLE") == DatabaseMetaData.columnNullable));
            }
        }
        return columns;
    }

    private static Set<String> loadPrimaryKeys(DatabaseMetaData metaData, String catalog,
                                               String tableSchema, String tableName) throws SQLException {
        Set<String> primaryKeys = new HashSet<>();
        try (ResultSet rs = metaData.getPrimaryKeys(catalog, tableSchema, tableName)) {
            while (rs.next()) {
                primaryKeys.add(rs.getString("COLUMN_NAME"));
            }
        }
        return primaryKeys;
    }

    private static String resolveDamengSchema(Connection conn, String username) throws SQLException {
        String schema = conn.getSchema();
        if (StrUtil.isNotBlank(schema)) {
            return schema;
        }
        return StrUtil.isNotBlank(username) ? username.toUpperCase(Locale.ROOT) : null;
    }

    public static boolean isDamengType(String dbType) {
        if (StrUtil.isBlank(dbType)) {
            return false;
        }
        String type = dbType.toLowerCase(Locale.ROOT);
        return type.contains("dm") || type.contains("dameng") || type.contains("达梦");
    }

    private static boolean isDameng(String dbType, DatabaseMetaData metaData) throws SQLException {
        if (isDamengType(dbType)) {
            return true;
        }
        String productName = metaData.getDatabaseProductName();
        return StrUtil.isNotBlank(productName) && productName.toLowerCase(Locale.ROOT).contains("dm");
    }

    private static boolean isSystemSchema(String schema) {
        if (StrUtil.isBlank(schema)) {
            return false;
        }
        return SYSTEM_SCHEMAS.contains(schema) || SYSTEM_SCHEMAS.contains(schema.toUpperCase(Locale.ROOT));
    }

    public static String buildResourceName(String tableSchema, String tableName) {
        if (StrUtil.isNotBlank(tableSchema)) {
            return tableSchema + "." + tableName;
        }
        return tableName;
    }

    public static String buildObjectKey(String tableSchema, String tableName) {
        return StrUtil.blankToDefault(tableSchema, "") + "|" + tableName;
    }
}
