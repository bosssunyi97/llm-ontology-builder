package com.cmict.agent.service;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.agent.entity.MetadataSkill;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.MetadataSkillMapper;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.core.util.cipher.Sm4Util;
import jakarta.annotation.Resource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.util.*;
import java.util.function.BiConsumer;

/**
 * 抽取数据库元数据并组织为可直接发送给大模型的结构化结果。
 */
@Slf4j
@Component
public class DatabaseMetadataTool {


    @Resource
    private SysPromptMapper sysPromptMapper;

    @Resource
    private ChatClient chatClient;

    @Resource
    private MetadataSkillMapper metadataSkillMapper;

    @Value("${agent.llm.timeout-seconds:120}")
    private long llmTimeoutSeconds;

    @Value("${agent.llm.retry-times:1}")
    private long llmRetryTimes;

    @Value("${agent.llm.retry-backoff-seconds:1}")
    private long llmRetryBackoffSeconds;

    /**
     * 抽取全部结构元数据 + 每表采样数据，并构建 skill（兼容旧调用）。
     */
    public void extractForLlm(DataSource dataSource, int sampleRowsPerTable) {
        extractForLlmInternal(dataSource, sampleRowsPerTable, null);
    }

    /**
     * 抽取 + LLM 分析 + 保存 skill，并返回可视化过程信息（同步）。
     */
    public ExtractTraceResult extractForLlmWithTrace(DataSource dataSource, int sampleRowsPerTable) {
        return extractForLlmInternal(dataSource, sampleRowsPerTable, null);
    }

    /**
     * 抽取 + LLM 分析 + 保存 skill，并通过回调输出流式事件。
     */
    public void extractForLlmWithTraceStreaming(DataSource dataSource, int sampleRowsPerTable,
                                                BiConsumer<String, Object> eventConsumer) {
        extractForLlmInternal(dataSource, sampleRowsPerTable, eventConsumer);
    }

    private ExtractTraceResult extractForLlmInternal(DataSource dataSource, int sampleRowsPerTable,
                                                     BiConsumer<String, Object> eventConsumer) {
        validateDataSource(dataSource);
        int rows = sampleRowsPerTable <= 0 ? 5 : sampleRowsPerTable;

        ExtractTraceResult trace = new ExtractTraceResult();
        trace.setDatasourceId(dataSource.getId());
        trace.setDatasourceName(dataSource.getDsName());
        addLog(trace, eventConsumer, "info", "开始连接数据源");

        String username = tryDecode(dataSource.getUsername());
        String password = tryDecode(dataSource.getPassword());

        try {
            if (StrUtil.isNotBlank(dataSource.getDriverClass())) {
                Class.forName(dataSource.getDriverClass());
            }

            try (Connection connection = DriverManager.getConnection(dataSource.getJdbcUrl(), username, password)) {
                DatabaseMetaData metaData = connection.getMetaData();
                trace.setDbProduct(metaData.getDatabaseProductName());
                trace.setDbVersion(metaData.getDatabaseProductVersion());
                addLog(trace, eventConsumer, "info", "连接成功，开始抽取元数据");

                LlmMetadataPayload payload = new LlmMetadataPayload();
                payload.setDatasourceId(dataSource.getId());
                payload.setDatasourceName(dataSource.getDsName());
                payload.setJdbcUrl(maskJdbcUrl(dataSource.getJdbcUrl()));
                payload.setDbProduct(metaData.getDatabaseProductName());
                payload.setDbVersion(metaData.getDatabaseProductVersion());

                List<TableMeta> tables = extractTables(metaData, connection.getCatalog());
                payload.setTables(tables);
                trace.setTotalTables(tables.size());
                addLog(trace, eventConsumer, "info", "元数据抽取完成，共 " + tables.size() + " 张表，开始采样");

                Map<String, List<Map<String, Object>>> samples = extractTableSamples(connection, tables, rows);
                payload.setSampleRows(samples);
                addLog(trace, eventConsumer, "info", "采样完成，每表采样行数：" + rows);

                List<TableMeta> tableMetas = buildPromptMaterial(payload);
                SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("table_metadata_to_skill");
                if (ObjectUtil.isEmpty(sysPrompt) || ObjectUtil.isEmpty(sysPrompt.getPromptContent())) {
                    throw new ParamErrorException("未找到系统提示词：table_metadata_to_skill");
                }

                for (TableMeta tableMeta : tableMetas) {
                    String tableDisplayName = StrUtil.blankToDefault(tableMeta.getTableRemark(), tableMeta.getTableName());
                    addLog(trace, eventConsumer, "info", "现在开始分析 " + tableDisplayName + " 表");

                    if (eventConsumer != null) {
                        Map<String, Object> tableStart = new LinkedHashMap<>();
                        tableStart.put("tableName", tableMeta.getTableName());
                        tableStart.put("tableRemark", tableMeta.getTableRemark());
                        eventConsumer.accept("table_start", tableStart);
                    }

                    TableAnalyzeResult tableResult = new TableAnalyzeResult();
                    tableResult.setTableName(tableMeta.getTableName());
                    tableResult.setTableRemark(tableMeta.getTableRemark());

                    try {
                        String rawContent = analyzeTableWithStream(
                                sysPrompt.getPromptContent(),
                                tableMeta,
                                tableResult,
                                eventConsumer
                        );

                        ThinkingSplit thinkingSplit = splitThinking(rawContent);
                        tableResult.setThinking(thinkingSplit.getThinking());
                        tableResult.setResult(thinkingSplit.getResult());

                        LambdaQueryWrapper<MetadataSkill> queryWrapper = new LambdaQueryWrapper<>();
                        queryWrapper.eq(MetadataSkill::getSkillCode, tableMeta.getTableName());
                        queryWrapper.eq(MetadataSkill::getDsId, dataSource.getId());
                        metadataSkillMapper.delete(queryWrapper);

                        MetadataSkill metadataSkill = new MetadataSkill();
                        metadataSkill.setSkillCode(tableMeta.getTableName());
                        metadataSkill.setSkillName("数据库表 " + tableDisplayName);
                        metadataSkill.setDsId(dataSource.getId());
                        metadataSkill.setDsName(dataSource.getDsName());
                        metadataSkill.setSkillContent(tableResult.getResult());
                        if (ObjectUtil.isNotEmpty(tableResult.getResult())) {
                            JSONObject jsonObject = JSONUtil.parseObj(tableResult.getResult());
                            if (ObjectUtil.isNotEmpty(jsonObject.get("description"))) {
                                metadataSkill.setDescription(jsonObject.get("description").toString());
                            }
                        }
                        metadataSkill.setUpdateTime(new Date());
                        metadataSkillMapper.insert(metadataSkill);

                        tableResult.setSuccess(true);
                        trace.setSuccessTables(trace.getSuccessTables() + 1);
                        addLog(trace, eventConsumer, "success", "完成表分析并保存 skill：" + tableMeta.getTableName());
                    } catch (Exception ex) {
                        tableResult.setSuccess(false);
                        tableResult.setErrorMessage(ex.getMessage());
                        trace.setFailedTables(trace.getFailedTables() + 1);
                        addLog(trace, eventConsumer, "error", "表分析失败：" + tableMeta.getTableName() + "，原因：" + ex.getMessage());
                    }

                    trace.getTableResults().add(tableResult);
                    if (eventConsumer != null) {
                        eventConsumer.accept("table_result", tableResult);
                    }
                }

                addLog(trace, eventConsumer, "success", "已完成。成功 " + trace.getSuccessTables() + " 张，失败 " + trace.getFailedTables() + " 张");
                if (eventConsumer != null) {
                    eventConsumer.accept("summary", trace);
                }
                return trace;
            }
        } catch (Exception e) {
            log.error("抽取数据库元数据失败, dsId={}, dsName={}", dataSource.getId(), dataSource.getDsName(), e);
            throw new ParamErrorException("抽取数据库元数据失败：" + e.getMessage());
        }
    }

    private void addLog(ExtractTraceResult trace, BiConsumer<String, Object> eventConsumer,
                        String type, String message) {
        TraceLog logItem = new TraceLog(type, message);
        trace.getLogs().add(logItem);
        if (eventConsumer != null) {
            eventConsumer.accept("log", logItem);
        }
    }

    private String analyzeTableWithStream(String systemPrompt,
                                          TableMeta tableMeta,
                                          TableAnalyzeResult tableResult,
                                          BiConsumer<String, Object> eventConsumer) {
        StringBuilder rawBuilder = new StringBuilder();
        var contentFlux = this.chatClient.prompt(systemPrompt)
                .user(tableMeta.getPromptMaterial())
                .stream()
                .content()
                .timeout(Duration.ofSeconds(Math.max(1, llmTimeoutSeconds)));

        if (eventConsumer == null) {
            contentFlux
                    .retryWhen(buildRetrySpec())
                    .doOnNext(chunk -> {
                        if (StrUtil.isBlank(chunk)) {
                            return;
                        }
                        rawBuilder.append(chunk);
                    })
                    .blockLast();
            return rawBuilder.toString();
        }

        contentFlux
                .retryWhen(buildRetrySpec())
                .doOnNext(chunk -> {
                    if (StrUtil.isBlank(chunk)) {
                        return;
                    }
                    rawBuilder.append(chunk);
                    ThinkingSplit split = splitThinkingForStreaming(rawBuilder.toString());
                    tableResult.setThinking(split.getThinking());
                    tableResult.setResult(split.getResult());

                    Map<String, Object> tableChunk = new LinkedHashMap<>();
                    tableChunk.put("tableName", tableMeta.getTableName());
                    tableChunk.put("tableRemark", tableMeta.getTableRemark());
                    tableChunk.put("chunk", chunk);
                    tableChunk.put("thinking", split.getThinking());
                    tableChunk.put("result", split.getResult());
                    eventConsumer.accept("table_chunk", tableChunk);
                })
                .blockLast();

        return rawBuilder.toString();
    }

    private Retry buildRetrySpec() {
        long retryTimes = Math.max(0, llmRetryTimes);
        long backoffSeconds = Math.max(1, llmRetryBackoffSeconds);
        return Retry.backoff(retryTimes, Duration.ofSeconds(backoffSeconds))
                .filter(this::isRetryableException);
    }

    private boolean isRetryableException(Throwable throwable) {
        if (throwable == null) {
            return false;
        }
        String msg = throwable.getMessage();
        if (StrUtil.isBlank(msg)) {
            return false;
        }
        String lower = msg.toLowerCase();
        return lower.contains("timeout")
                || lower.contains("timed out")
                || lower.contains("429")
                || lower.contains("502")
                || lower.contains("503")
                || lower.contains("504")
                || lower.contains("connection reset")
                || lower.contains("connection refused");
    }

    private ThinkingSplit splitThinkingForStreaming(String rawContent) {
        if (StrUtil.isBlank(rawContent)) {
            return new ThinkingSplit("", "");
        }
        String content = rawContent.trim();

        if (content.startsWith("<think>")) {
            int endIdx = content.indexOf("</think>");
            if (endIdx >= 0) {
                return new ThinkingSplit(
                        content.substring("<think>".length(), endIdx).trim(),
                        content.substring(endIdx + "</think>".length()).trim()
                );
            }
            return new ThinkingSplit(content.substring("<think>".length()).trim(), "");
        }

        if (content.startsWith("<thinking>")) {
            int endIdx = content.indexOf("</thinking>");
            if (endIdx >= 0) {
                return new ThinkingSplit(
                        content.substring("<thinking>".length(), endIdx).trim(),
                        content.substring(endIdx + "</thinking>".length()).trim()
                );
            }
            return new ThinkingSplit(content.substring("<thinking>".length()).trim(), "");
        }

        return new ThinkingSplit("", content);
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

    private ThinkingSplit splitThinking(String rawContent) {
        if (StrUtil.isBlank(rawContent)) {
            return new ThinkingSplit("", "");
        }
        String content = rawContent.trim();

        String[] thinkTags = new String[]{"<think>", "<thinking>"};
        String[] thinkEndTags = new String[]{"</think>", "</thinking>"};

        for (int i = 0; i < thinkTags.length; i++) {
            String startTag = thinkTags[i];
            String endTag = thinkEndTags[i];
            if (content.startsWith(startTag) && content.contains(endTag)) {
                int endIdx = content.indexOf(endTag);
                String thinking = content.substring(startTag.length(), endIdx).trim();
                String result = content.substring(endIdx + endTag.length()).trim();
                return new ThinkingSplit(thinking, result);
            }
        }

        return new ThinkingSplit("", content);
    }

    /**
     * 构造给大模型的原始输入文本（DDL-like + sample JSON）。
     */
    private List<TableMeta> buildPromptMaterial(LlmMetadataPayload payload) {
//        sb.append("[DB] ").append(payload.getDbProduct())
//                .append(" ").append(payload.getDbVersion()).append("\n");
//        sb.append("[DATASOURCE] ").append(payload.getDatasourceName())
//                .append(" (").append(payload.getDatasourceId()).append(")\n");
//        sb.append("[JDBC] ").append(payload.getJdbcUrl()).append("\n\n");

        List<TableMeta> tables = payload.getTables();
        for (TableMeta table : tables) {
            StringBuilder sb = new StringBuilder();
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
            table.setPromptMaterial((sb.toString()));
        }
        return tables;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ThinkingSplit {
        private String thinking;
        private String result;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TraceLog {
        /** info/success/error */
        private String type;
        private String message;
    }

    @Data
    @Accessors(chain = true)
    public static class TableAnalyzeResult {
        private String tableName;
        private String tableRemark;
        private String thinking;
        private String result;
        private Boolean success;
        private String errorMessage;
    }

    @Data
    @Accessors(chain = true)
    public static class ExtractTraceResult {
        private String datasourceId;
        private String datasourceName;
        private String dbProduct;
        private String dbVersion;
        private Integer totalTables = 0;
        private Integer successTables = 0;
        private Integer failedTables = 0;
        private List<TraceLog> logs = new ArrayList<>();
        private List<TableAnalyzeResult> tableResults = new ArrayList<>();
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
        // 构造给大模型用的文本素材
        private String promptMaterial;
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
