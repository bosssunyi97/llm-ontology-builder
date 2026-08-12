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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * JDBC DatabaseMetaData 元数据抽取，兼容 MySQL 与达梦。
 */
public final class SchemaMetaIntrospector {

    private static final Set<String> SYSTEM_SCHEMAS = Set.of(
            "information_schema", "mysql", "performance_schema", "sys",
            "SYS", "SYSTEM", "CTISYS"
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

    /** 列出表并加载全部字段（兼容旧调用） */
    public static List<TableMeta> introspect(Connection conn, String dbType, String username) throws SQLException {
        List<TableMeta> tables = listTables(conn, dbType, username);
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        String catalog = dameng ? null : conn.getCatalog();
        for (TableMeta table : tables) {
            table.setColumns(loadColumns(metaData, catalog, table.getTableSchema(), table.getTableName()));
        }
        return tables;
    }

    /** 仅列出表（不含字段），用于进度统计 */
    public static List<TableMeta> listTables(Connection conn, String dbType, String username) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        String catalog = dameng ? null : conn.getCatalog();
        String schemaPattern = dameng ? resolveDamengSchema(conn, username) : null;

        Map<String, String> commentMap = dameng
                ? loadDamengTableComments(conn, schemaPattern)
                : loadMysqlTableComments(conn, catalog);

        List<TableMeta> tables = new ArrayList<>();
        try (ResultSet rs = metaData.getTables(catalog, schemaPattern, "%", new String[]{"TABLE"})) {
            while (rs.next()) {
                String tableSchema = rs.getString("TABLE_SCHEM");
                if (StrUtil.isBlank(tableSchema)) {
                    tableSchema = rs.getString("TABLE_CAT");
                }
                String tableName = rs.getString("TABLE_NAME");
                if (StrUtil.isBlank(tableName) || isSystemSchema(tableSchema)) {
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
        return tables;
    }

    /** 为单表加载字段 */
    public static void fillColumns(Connection conn, String dbType, TableMeta table) throws SQLException {
        DatabaseMetaData metaData = conn.getMetaData();
        boolean dameng = isDameng(dbType, metaData);
        String catalog = dameng ? null : conn.getCatalog();
        table.setColumns(loadColumns(metaData, catalog, table.getTableSchema(), table.getTableName()));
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
                // fallback USER_TAB_COMMENTS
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

    private static boolean isDameng(String dbType, DatabaseMetaData metaData) throws SQLException {
        if (StrUtil.isNotBlank(dbType)) {
            String type = dbType.toLowerCase(Locale.ROOT);
            if (type.contains("dm") || type.contains("dameng") || type.contains("达梦")) {
                return true;
            }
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
