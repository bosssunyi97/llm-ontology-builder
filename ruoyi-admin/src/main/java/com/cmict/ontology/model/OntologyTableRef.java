package com.cmict.ontology.model;

import cn.hutool.core.util.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OntologyTableRef implements Serializable {
    private static final long serialVersionUID = 1L;

    private String schema;
    private String table;

    public String objectKey() {
        return StrUtil.blankToDefault(schema, "") + "|" + StrUtil.nullToEmpty(table);
    }

    public String qualifiedName() {
        if (StrUtil.isNotBlank(schema)) {
            return schema + "." + table;
        }
        return table;
    }

    public boolean matches(String tableSchema, String tableName) {
        if (StrUtil.isBlank(table) || StrUtil.isBlank(tableName)) {
            return false;
        }
        if (!table.equalsIgnoreCase(tableName)) {
            return false;
        }
        if (StrUtil.isBlank(schema) || StrUtil.isBlank(tableSchema)) {
            return true;
        }
        return schema.equalsIgnoreCase(tableSchema);
    }

    public static OntologyTableRef of(String schema, String table) {
        return new OntologyTableRef(schema, table);
    }
}
