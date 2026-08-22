package com.cmict.ontology.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.dbapi.entity.DataSourceObject;
import com.cmict.dbapi.entity.DataSourceObjectProperty;
import com.cmict.dbapi.mapper.DataSourceObjectMapper;
import com.cmict.dbapi.mapper.DataSourceObjectPropertyMapper;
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
        return listObjects(dsId).size();
    }

    public List<String> listTableNames(String dsId) {
        return listObjects(dsId).stream()
                .map(DataSourceObject::getTableName)
                .filter(StrUtil::isNotBlank)
                .toList();
    }

    public String buildSchemaText(String dsId) {
        List<DataSourceObject> objects = listObjects(dsId);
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

    public String buildSchemaTextForTables(String dsId, List<String> tables) {
        if (tables == null || tables.isEmpty()) {
            return buildSchemaText(dsId);
        }
        String full = buildSchemaText(dsId);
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
        List<DataSourceObject> objects = listObjects(dsId);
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
        return objectMapper.selectList(new LambdaQueryWrapper<DataSourceObject>()
                .eq(DataSourceObject::getDsId, dsId)
                .eq(DataSourceObject::getDeleted, 0)
                .orderByAsc(DataSourceObject::getTableName));
    }

    private List<DataSourceObjectProperty> listProperties(String dsId) {
        return propertyMapper.selectList(new LambdaQueryWrapper<DataSourceObjectProperty>()
                .eq(DataSourceObjectProperty::getDsId, dsId)
                .eq(DataSourceObjectProperty::getDeleted, 0));
    }
}
