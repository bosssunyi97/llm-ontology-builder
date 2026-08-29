package com.cmict.ontology.support;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.cmict.dbapi.model.dto.DataSourceTableRefDTO;
import com.cmict.ontology.model.OntologyTableRef;

import java.util.ArrayList;
import java.util.List;

public final class OntologyTableRefs {

    private OntologyTableRefs() {
    }

    public static List<OntologyTableRef> fromDto(List<DataSourceTableRefDTO> raw) {
        List<OntologyTableRef> out = new ArrayList<>();
        if (raw == null) {
            return out;
        }
        for (DataSourceTableRefDTO item : raw) {
            if (item == null || StrUtil.isBlank(item.getTableName())) {
                continue;
            }
            out.add(OntologyTableRef.of(item.getTableSchema(), item.getTableName()));
        }
        return out;
    }

    public static List<OntologyTableRef> fromJson(String json) {
        List<OntologyTableRef> out = new ArrayList<>();
        if (StrUtil.isBlank(json)) {
            return out;
        }
        try {
            JSONArray arr = JSONUtil.parseArray(json);
            for (int i = 0; i < arr.size(); i++) {
                JSONObject item = arr.getJSONObject(i);
                if (item == null) {
                    continue;
                }
                String table = StrUtil.blankToDefault(item.getStr("table"), item.getStr("tableName"));
                if (StrUtil.isBlank(table)) {
                    continue;
                }
                String schema = StrUtil.blankToDefault(item.getStr("schema"), item.getStr("tableSchema"));
                out.add(OntologyTableRef.of(schema, table));
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static String toJson(List<OntologyTableRef> refs) {
        JSONArray arr = new JSONArray();
        if (refs != null) {
            for (OntologyTableRef ref : refs) {
                if (ref == null || StrUtil.isBlank(ref.getTable())) {
                    continue;
                }
                JSONObject item = new JSONObject(true);
                item.set("schema", ref.getSchema());
                item.set("table", ref.getTable());
                arr.add(item);
            }
        }
        return arr.toString();
    }
}
