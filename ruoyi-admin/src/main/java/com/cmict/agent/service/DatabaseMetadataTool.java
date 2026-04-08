package com.cmict.agent.service;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.core.util.cipher.Sm4Util;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 抽取数据库元数据并组织为可直接发送给大模型的结构化结果。
 */
@Slf4j
@Component
public class DatabaseMetadataTool {

    /**
     * 抽取全部结构元数据 + 每表采样数据。
     *
     * @param dataSource 数据源实体（可传库中加密的 username/password）
     * @param sampleRowsPerTable 每表采样行数，建议 3~20
     */
    public LlmMetadataPayload extractForLlm(DataSource dataSource, int sampleRowsPerTable) {
        validateDataSource(dataSource);
        int rows = sampleRowsPerTable <= 0 ? 5 : sampleRowsPerTable;

        String username = tryDecode(dataSource.getUsername());
        String password = tryDecode(dataSource.getPassword());

        try {
            if (StrUtil.isNotBlank(dataSource.getDriverClass())) {
                Class.forName(dataSource.getDriverClass());
            }

            try (Connection connection = DriverManager.getConnection(dataSource.getJdbcUrl(), username, password)) {
                DatabaseMetaData metaData = connection.getMetaData();

                LlmMetadataPayload payload = new LlmMetadataPayload();
                payload.setDatasourceId(dataSource.getId());
                payload.setDatasourceName(dataSource.getDsName());
                payload.setJdbcUrl(maskJdbcUrl(dataSource.getJdbcUrl()));
                payload.setDbProduct(metaData.getDatabaseProductName());
                payload.setDbVersion(metaData.getDatabaseProductVersion());

                List<TableMeta> tables = extractTables(metaData, connection.getCatalog());
                payload.setTables(tables);

                Map<String, List<Map<String, Object>>> samples = extractTableSamples(connection, tables, rows);
                payload.setSampleRows(samples);

                payload.setPromptMaterial(buildPromptMaterial(payload));
                return payload;
            }
        } catch (Exception e) {
            log.error("抽取数据库元数据失败, dsId={}, dsName={}", dataSource.getId(), dataSource.getDsName(), e);
            throw new ParamErrorException("抽取数据库元数据失败：" + e.getMessage());
        }
    }

    private void validateDataSource(DataSource dataSource) {
        if (dataSource == null) {
            throw new ParamErrorException("数据源不能为空");
        }
        if (StrUtil.isBlank(dataSource.getJdbcUrl())) {
            throw new ParamErrorException("数据源jdbcUrl不能为空");
        }
        if (StrUtil.isBlank(dataSource.getUsername())) {
            throw new ParamErrorException("数据源username不能为空");
        }
    }

    private String tryDecode(String text) {
        if (StrUtil.isBlank(text)) {
            return text;
        }
        try {
            return Sm4Util.decode(text);
        } catch (Exception ignored) {
            return text;
        }
    }

    private String maskJdbcUrl(String jdbcUrl) {
        if (StrUtil.isBlank(jdbcUrl)) {
            return jdbcUrl;
        }
        int i = jdbcUrl.indexOf('?');
        return i > -1 ? jdbcUrl.substring(0, i) : jdbcUrl;
    }

    private List<TableMeta> extractTables(DatabaseMetaData metaData, String catalog) throws Exception {
        String dbProduct = "";
        try {
            dbProduct = metaData.getDatabaseProductName().toLowerCase();
        } catch (Exception ignored) {
        }

        // DM8：catalog 为 null，schema 为当前用户名（大写），需要用 schema 过滤，否则会抽出全部系统 schema 的表
        // MySQL：catalog = 当前库名，schema = null
        String schemaPattern = null;
        String catalogPattern = catalog;
        if (dbProduct.contains("dm") || dbProduct.contains("达梦")) {
            schemaPattern = metaData.getUserName() != null ? metaData.getUserName().toUpperCase() : null;
            catalogPattern = null;
        }

        List<TableMeta> tables = new ArrayList<>();
        try (ResultSet rs = metaData.getTables(catalogPattern, schemaPattern, "%", new String[]{"TABLE", "VIEW"})) {
            while (rs.next()) {
                String tableCatalog = rs.getString("TABLE_CAT");
                String tableSchema = rs.getString("TABLE_SCHEM");
                String tableName = rs.getString("TABLE_NAME");

                TableMeta table = new TableMeta();
                table.setCatalog(tableCatalog);
                table.setSchema(tableSchema);
                table.setTableName(tableName);
                table.setTableType(rs.getString("TABLE_TYPE"));
                table.setTableRemark(rs.getString("REMARKS"));
                table.setColumns(extractColumns(metaData, tableCatalog, tableSchema, tableName));
                table.setPrimaryKeys(extractPrimaryKeys(metaData, tableCatalog, tableSchema, tableName));
                table.setForeignKeys(extractForeignKeys(metaData, tableCatalog, tableSchema, tableName));
                tables.add(table);
            }
        }
        return tables;
    }

    private List<ColumnMeta> extractColumns(DatabaseMetaData metaData, String catalog, String schema, String table)
            throws Exception {
        List<ColumnMeta> columns = new ArrayList<>();
        try (ResultSet rs = metaData.getColumns(catalog, schema, table, "%")) {
            while (rs.next()) {
                ColumnMeta c = new ColumnMeta();
                c.setColumnName(rs.getString("COLUMN_NAME"));
                c.setTypeName(rs.getString("TYPE_NAME"));
                c.setDataType(rs.getInt("DATA_TYPE"));
                c.setColumnSize(rs.getInt("COLUMN_SIZE"));
                c.setDecimalDigits(rs.getInt("DECIMAL_DIGITS"));
                c.setNullable(rs.getInt("NULLABLE") == DatabaseMetaData.columnNullable);
                c.setDefaultValue(rs.getString("COLUMN_DEF"));
                c.setAutoIncrement("YES".equalsIgnoreCase(rs.getString("IS_AUTOINCREMENT")));
                c.setGenerated("YES".equalsIgnoreCase(rs.getString("IS_GENERATEDCOLUMN")));
                c.setOrdinalPosition(rs.getInt("ORDINAL_POSITION"));
                c.setRemark(rs.getString("REMARKS"));
                columns.add(c);
            }
        }
        return columns;
    }

    private List<String> extractPrimaryKeys(DatabaseMetaData metaData, String catalog, String schema, String table)
            throws Exception {
        Map<Short, String> sorted = new LinkedHashMap<>();
        try (ResultSet rs = metaData.getPrimaryKeys(catalog, schema, table)) {
            while (rs.next()) {
                sorted.put(rs.getShort("KEY_SEQ"), rs.getString("COLUMN_NAME"));
            }
        }
        return new ArrayList<>(sorted.values());
    }

    private List<ForeignKeyMeta> extractForeignKeys(DatabaseMetaData metaData, String catalog, String schema, String table)
            throws Exception {
        List<ForeignKeyMeta> keys = new ArrayList<>();
        try (ResultSet rs = metaData.getImportedKeys(catalog, schema, table)) {
            while (rs.next()) {
                ForeignKeyMeta fk = new ForeignKeyMeta();
                fk.setFkName(rs.getString("FK_NAME"));
                fk.setFkColumn(rs.getString("FKCOLUMN_NAME"));
                fk.setPkTable(rs.getString("PKTABLE_NAME"));
                fk.setPkColumn(rs.getString("PKCOLUMN_NAME"));
                fk.setKeySeq(rs.getShort("KEY_SEQ"));
                keys.add(fk);
            }
        }
        return keys;
    }

    private Map<String, List<Map<String, Object>>> extractTableSamples(Connection connection, List<TableMeta> tables, int sampleRows) {
        Map<String, List<Map<String, Object>>> samples = new LinkedHashMap<>();
        String dbProduct = "";
        try {
            dbProduct = connection.getMetaData().getDatabaseProductName().toLowerCase();
        } catch (Exception ignored) {
        }

        for (TableMeta table : tables) {
            String tableKey = buildTableKey(table);
            String tableRef = buildTableReference(table, dbProduct);
            String sql = buildSampleSql(dbProduct, tableRef, sampleRows);

            try (Statement st = connection.createStatement();
                 ResultSet rs = st.executeQuery(sql)) {
                List<Map<String, Object>> rows = new ArrayList<>();
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();

                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    for (int i = 1; i <= colCount; i++) {
                        row.put(meta.getColumnLabel(i), rs.getObject(i));
                    }
                    rows.add(row);
                }
                samples.put(tableKey, rows);
            } catch (Exception ex) {
                log.warn("采样表数据失败: table={}, reason={}", tableKey, ex.getMessage());
                samples.put(tableKey, new ArrayList<>());
            }
        }
        return samples;
    }

    private String buildTableKey(TableMeta table) {
        // MySQL 的 schema 等于 catalog（库名），没有独立 schema 概念，key 直接用表名即可
        // DM8 的 schema 为用户名，需要带上
        return StrUtil.isNotBlank(table.getSchema())
                ? table.getSchema() + "." + table.getTableName()
                : table.getTableName();
    }

    /**
     * 构建 SQL 中的表引用：
     * - MySQL  使用反引号：`tableName` 或 `catalog`.`tableName`
     * - DM8    使用双引号："SCHEMA"."TABLE"
     */
    private String buildTableReference(TableMeta table, String dbProduct) {
        boolean isMysql = dbProduct.contains("mysql");
        if (isMysql) {
            // MySQL 无 schema（schema == catalog），直接引用表名
            return "`" + table.getTableName() + "`";
        }
        // DM8 / 其他：双引号，带 schema
        if (StrUtil.isNotBlank(table.getSchema())) {
            return "\"" + table.getSchema() + "\".\"" + table.getTableName() + "\"";
        }
        return "\"" + table.getTableName() + "\"";
    }

    private String buildSampleSql(String dbProduct, String tableRef, int rows) {
        // MySQL 和 DM8 都支持 LIMIT 语法
        return "SELECT * FROM " + tableRef + " LIMIT " + rows;
    }

    /**
     * 构造给大模型的原始输入文本（DDL-like + sample JSON）。
     */
    private String buildPromptMaterial(LlmMetadataPayload payload) {
        StringBuilder sb = new StringBuilder();
//        sb.append("[DB] ").append(payload.getDbProduct())
//                .append(" ").append(payload.getDbVersion()).append("\n");
//        sb.append("[DATASOURCE] ").append(payload.getDatasourceName())
//                .append(" (").append(payload.getDatasourceId()).append(")\n");
//        sb.append("[JDBC] ").append(payload.getJdbcUrl()).append("\n\n");

        for (TableMeta table : payload.getTables()) {
            String tableKey = buildTableKey(table);
            sb.append("TABLE ").append(tableKey).append("  ").append(table.tableRemark).append("   ").append(" (");
            for (int i = 0; i < table.getColumns().size(); i++) {
                ColumnMeta c = table.getColumns().get(i);
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(c.getColumnName()).append(" ").append(c.getTypeName());
                if (!Boolean.TRUE.equals(c.getNullable())) {
                    sb.append(" ").append(" NOT NULL");
                }
                if (ObjectUtil.isNotEmpty(c.getRemark())) {
                    sb.append(" COMMENT: '").append(c.getRemark()).append("'");
                }
            }
            sb.append(")\n");

            if (!table.getPrimaryKeys().isEmpty()) {
                sb.append("  PK: ").append(table.getPrimaryKeys()).append("\n");
            }
            if (!table.getForeignKeys().isEmpty()) {
                sb.append("  FK: ").append(table.getForeignKeys()).append("\n");
            }
            List<Map<String, Object>> sample = payload.getSampleRows().getOrDefault(tableKey, new ArrayList<>());
            sb.append("  SAMPLE: ").append(sample).append("\n\n");
        }
        return sb.toString();
    }

    @Data
    @Accessors(chain = true)
    public static class LlmMetadataPayload {
        private String datasourceId;
        private String datasourceName;
        private String jdbcUrl;
        private String dbProduct;
        private String dbVersion;

        /** 全量结构元数据 */
        private List<TableMeta> tables = new ArrayList<>();

        /** 每表采样数据（key: schema.table / table） */
        private Map<String, List<Map<String, Object>>> sampleRows = new LinkedHashMap<>();

        /** 直接给大模型用的文本素材 */
        private String promptMaterial;
    }

    @Data
    @Accessors(chain = true)
    public static class TableMeta {
        private String catalog;
        private String schema;
        private String tableName;
        private String tableType;
        private String tableRemark;
        private List<ColumnMeta> columns = new ArrayList<>();
        private List<String> primaryKeys = new ArrayList<>();
        private List<ForeignKeyMeta> foreignKeys = new ArrayList<>();
    }

    @Data
    @Accessors(chain = true)
    public static class ColumnMeta {
        private String columnName;
        private String typeName;
        private Integer dataType;
        private Integer columnSize;
        private Integer decimalDigits;
        private Boolean nullable;
        private String defaultValue;
        private Boolean autoIncrement;
        private Boolean generated;
        private Integer ordinalPosition;
        private String remark;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Accessors(chain = true)
    public static class ForeignKeyMeta {
        private String fkName;
        private String fkColumn;
        private String pkTable;
        private String pkColumn;
        private Short keySeq;
    }
}
