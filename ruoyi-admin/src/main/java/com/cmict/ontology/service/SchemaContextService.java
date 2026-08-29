package com.cmict.ontology.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.dbapi.entity.DataSourceObject;
import com.cmict.dbapi.entity.DataSourceObjectProperty;
import com.cmict.dbapi.mapper.DataSourceObjectMapper;
import com.cmict.dbapi.mapper.DataSourceObjectPropertyMapper;
import com.cmict.ontology.model.OntologyTableRef;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** 从 t_data_source_object 拼接 Schema 文本 */
@Service
@RequiredArgsConstructor
public class SchemaContextService {

    private final DataSourceObjectMapper objectMapper;
    private final DataSourceObjectPropertyMapper propertyMapper;

    public int countTables(String dsId) {
        return countTables(dsId, null);
    }

    public int countTables(String dsId, List<OntologyTableRef> scope) {
        return listObjects(dsId, scope).size();
    }

    public List<String> listTableNames(String dsId) {
        return listTableNames(dsId, null);
    }

    public List<String> listTableNames(String dsId, List<OntologyTableRef> scope) {
        return listObjects(dsId, scope).stream()
                .map(o -> StrUtil.isNotBlank(o.getTableSchema())
                        ? o.getTableSchema() + "." + o.getTableName()
                        : o.getTableName())
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    public String buildSchemaText(String dsId) {
        return buildSchemaText(dsId, null);
    }

    public String buildSchemaText(String dsId, List<OntologyTableRef> scope) {
        List<DataSourceObject> objects = listObjects(dsId, scope);
        if (objects.isEmpty()) {
            return "";
        }
        Map<String, List<DataSourceObjectProperty>> propMap = listProperties(dsId).stream()
                .collect(Collectors.groupingBy(DataSourceObjectProperty::getObjectId));

        StringBuilder sb = new StringBuilder();
        sb.append("# 数据源 Schema\n");
        sb.append("dsId: ").append(dsId).append("\n");
        sb.append("tableCount: ").append(objects.size()).append("\n\n");

        for (DataSourceObject obj : objects) {
            sb.append("## TABLE: ");
            if (StrUtil.isNotBlank(obj.getTableSchema())) {
                sb.append(obj.getTableSchema()).append(".");
            }
            sb.append(obj.getTableName()).append("\n");
            if (StrUtil.isNotBlank(obj.getTableComment())) {
                sb.append("comment: ").append(obj.getTableComment()).append("\n");
            }
            if (StrUtil.isNotBlank(obj.getLabel())) {
                sb.append("label: ").append(obj.getLabel()).append("\n");
            }
            if (StrUtil.isNotBlank(obj.getDescription())) {
                sb.append("description: ").append(obj.getDescription()).append("\n");
            }

            List<DataSourceObjectProperty> props = propMap.getOrDefault(obj.getId(), List.of());
            props.sort(Comparator.comparing(p -> p.getOrdinalPosition() != null ? p.getOrdinalPosition() : 0));
            for (DataSourceObjectProperty prop : props) {
                sb.append("- COLUMN: ").append(prop.getColumnName())
                        .append(" | type=").append(prop.getDataType());
                if (Integer.valueOf(1).equals(prop.getIsPk())) {
                    sb.append(" | PK");
                }
                if (Integer.valueOf(0).equals(prop.getIsNullable())) {
                    sb.append(" | NOT NULL");
                }
                if (StrUtil.isNotBlank(prop.getColumnComment())) {
                    sb.append(" | comment=").append(prop.getColumnComment());
                }
                if (StrUtil.isNotBlank(prop.getEnumValues())) {
                    sb.append(" | enum=").append(prop.getEnumValues());
                }
                sb.append("\n");
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    /**
     * 单对象重分析：只拼该表的完整字段（含注释、主键、枚举）。
     */
    public String buildSchemaTextForTable(String dsId, String tableName) {
        if (StrUtil.isBlank(tableName)) {
            return "";
        }
        DataSourceObject matched = findObjectByTable(dsId, tableName);
        if (matched == null) {
            return buildSchemaTextForTables(dsId, List.of(tableName));
        }
        Map<String, List<DataSourceObjectProperty>> propMap = listProperties(dsId).stream()
                .collect(Collectors.groupingBy(DataSourceObjectProperty::getObjectId));
        StringBuilder sb = new StringBuilder();
        sb.append("# 当前对象对应表（扫描结果）\n");
        appendTableBlock(sb, matched, propMap.getOrDefault(matched.getId(), List.of()));
        return sb.toString();
    }

    public DataSourceObject findObjectByTable(String dsId, String tableName) {
        if (StrUtil.isBlank(tableName)) {
            return null;
        }
        String needle = tableName.trim();
        String shortName = needle.contains(".") ? needle.substring(needle.lastIndexOf('.') + 1) : needle;
        return listObjects(dsId).stream()
                .filter(o -> tableMatches(o, needle, shortName))
                .findFirst()
                .orElse(null);
    }

    public List<DataSourceObjectProperty> listColumnsForTable(String dsId, String tableName) {
        DataSourceObject matched = findObjectByTable(dsId, tableName);
        if (matched == null) {
            return List.of();
        }
        return listProperties(dsId).stream()
                .filter(p -> matched.getId().equals(p.getObjectId()))
                .sorted(Comparator.comparing(p -> p.getOrdinalPosition() != null ? p.getOrdinalPosition() : 0))
                .toList();
    }

    private boolean tableMatches(DataSourceObject obj, String needle, String shortName) {
        String full = StrUtil.isNotBlank(obj.getTableSchema())
                ? obj.getTableSchema() + "." + obj.getTableName()
                : obj.getTableName();
        return equalsIgnore(obj.getTableName(), shortName)
                || equalsIgnore(obj.getResourceName(), needle)
                || equalsIgnore(full, needle);
    }

    private boolean equalsIgnore(String a, String b) {
        return StrUtil.isNotBlank(a) && StrUtil.isNotBlank(b) && a.equalsIgnoreCase(b);
    }

    private void appendTableBlock(StringBuilder sb, DataSourceObject obj, List<DataSourceObjectProperty> props) {
        sb.append("## TABLE: ");
        if (StrUtil.isNotBlank(obj.getTableSchema())) {
            sb.append(obj.getTableSchema()).append(".");
        }
        sb.append(obj.getTableName()).append("\n");
        if (StrUtil.isNotBlank(obj.getTableComment())) {
            sb.append("comment: ").append(obj.getTableComment()).append("\n");
        }
        if (StrUtil.isNotBlank(obj.getLabel())) {
            sb.append("label: ").append(obj.getLabel()).append("\n");
        }
        if (StrUtil.isNotBlank(obj.getDescription())) {
            sb.append("description: ").append(obj.getDescription()).append("\n");
        }
        List<DataSourceObjectProperty> sorted = new java.util.ArrayList<>(props);
        sorted.sort(Comparator.comparing(p -> p.getOrdinalPosition() != null ? p.getOrdinalPosition() : 0));
        for (DataSourceObjectProperty prop : sorted) {
            sb.append("- COLUMN: ").append(prop.getColumnName())
                    .append(" | type=").append(prop.getDataType());
            if (Integer.valueOf(1).equals(prop.getIsPk())) {
                sb.append(" | PK");
            }
            if (Integer.valueOf(0).equals(prop.getIsNullable())) {
                sb.append(" | NOT NULL");
            }
            if (StrUtil.isNotBlank(prop.getColumnComment())) {
                sb.append(" | comment=").append(prop.getColumnComment());
            }
            if (StrUtil.isNotBlank(prop.getDescription())) {
                sb.append(" | desc=").append(prop.getDescription());
            }
            if (StrUtil.isNotBlank(prop.getEnumValues())) {
                sb.append(" | enum=").append(prop.getEnumValues());
            }
            sb.append("\n");
        }
        sb.append("\n");
    }

    public String buildSchemaTextForTables(String dsId, List<String> tables) {
        return buildSchemaTextForTables(dsId, tables, null);
    }

    public String buildSchemaTextForTables(String dsId, List<String> tables, List<OntologyTableRef> scope) {
        if (tables == null || tables.isEmpty()) {
            return buildSchemaText(dsId, scope);
        }
        String full = buildSchemaText(dsId, scope);
        StringBuilder sb = new StringBuilder();
        sb.append("# 任务相关 Schema 片段\n");
        for (String table : tables) {
            String marker = "## TABLE: ";
            int idx = full.indexOf(marker);
            while (idx >= 0) {
                int lineEnd = full.indexOf('\n', idx);
                String line = lineEnd > idx ? full.substring(idx, lineEnd) : full.substring(idx);
                if (line.contains(table)) {
                    int nextTable = full.indexOf(marker, idx + marker.length());
                    if (nextTable < 0) {
                        sb.append(full, idx, full.length());
                    } else {
                        sb.append(full, idx, nextTable);
                    }
                    sb.append("\n");
                    break;
                }
                idx = full.indexOf(marker, idx + marker.length());
            }
        }
        if (sb.length() <= 30) {
            return full;
        }
        return sb.toString();
    }

    /**
     * 分析阶段用的精简 Schema：表 + 注释 + 主键/外键线索字段名，避免上下文过大导致首包超时。
     */
    public String buildSchemaSummaryText(String dsId) {
        return buildSchemaSummaryText(dsId, null);
    }

    public String buildSchemaSummaryText(String dsId, List<OntologyTableRef> scope) {
        List<DataSourceObject> objects = listObjects(dsId, scope);
        if (objects.isEmpty()) {
            return "";
        }
        Map<String, List<DataSourceObjectProperty>> propMap = listProperties(dsId).stream()
                .collect(Collectors.groupingBy(DataSourceObjectProperty::getObjectId));

        StringBuilder sb = new StringBuilder();
        sb.append("# 数据源 Schema 摘要\n");
        sb.append("dsId: ").append(dsId).append("\n");
        sb.append("tableCount: ").append(objects.size()).append("\n\n");

        for (DataSourceObject obj : objects) {
            sb.append("- TABLE: ");
            if (StrUtil.isNotBlank(obj.getTableSchema())) {
                sb.append(obj.getTableSchema()).append(".");
            }
            sb.append(obj.getTableName());
            if (StrUtil.isNotBlank(obj.getTableComment())) {
                sb.append(" // ").append(obj.getTableComment());
            }
            List<DataSourceObjectProperty> props = propMap.getOrDefault(obj.getId(), List.of());
            List<String> pkCols = props.stream()
                    .filter(p -> Integer.valueOf(1).equals(p.getIsPk()))
                    .map(DataSourceObjectProperty::getColumnName)
                    .toList();
            if (!pkCols.isEmpty()) {
                sb.append(" | PK=").append(String.join(",", pkCols));
            }
            // 最多附带 8 个关键字段名，帮助域划分
            List<String> colNames = props.stream()
                    .sorted(Comparator.comparing(p -> p.getOrdinalPosition() != null ? p.getOrdinalPosition() : 0))
                    .map(DataSourceObjectProperty::getColumnName)
                    .limit(8)
                    .toList();
            if (!colNames.isEmpty()) {
                sb.append(" | cols=").append(String.join(",", colNames));
                if (props.size() > colNames.size()) {
                    sb.append("...");
                }
            }
            sb.append("\n");
        }
        return sb.toString();
    }

    private List<DataSourceObject> listObjects(String dsId) {
        return listObjects(dsId, null);
    }

    public List<DataSourceObject> listObjects(String dsId, List<OntologyTableRef> scope) {
        List<DataSourceObject> all = objectMapper.selectList(new LambdaQueryWrapper<DataSourceObject>()
                .eq(DataSourceObject::getDsId, dsId)
                .eq(DataSourceObject::getDeleted, 0)
                .orderByAsc(DataSourceObject::getTableSchema)
                .orderByAsc(DataSourceObject::getTableName));
        if (scope == null || scope.isEmpty()) {
            return all;
        }
        return all.stream().filter(o -> inScope(o, scope)).toList();
    }

    private boolean inScope(DataSourceObject obj, List<OntologyTableRef> scope) {
        return scope.stream().anyMatch(r -> r.matches(obj.getTableSchema(), obj.getTableName()));
    }

    private List<DataSourceObjectProperty> listProperties(String dsId) {
        return propertyMapper.selectList(new LambdaQueryWrapper<DataSourceObjectProperty>()
                .eq(DataSourceObjectProperty::getDsId, dsId)
                .eq(DataSourceObjectProperty::getDeleted, 0));
    }
}
