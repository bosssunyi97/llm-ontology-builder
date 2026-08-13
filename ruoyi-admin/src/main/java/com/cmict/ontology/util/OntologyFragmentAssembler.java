package com.cmict.ontology.util;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import lombok.extern.slf4j.Slf4j;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * ??????? Worker ???????? objectDocs ?? Worker ?????????? Merger ??????????
 * 50+ ??? LLM ??????? JSON ?? max_tokens ????
 */
@Slf4j
public final class OntologyFragmentAssembler {

    private OntologyFragmentAssembler() {
    }

    public static JSONObject assemble(Map<String, String> partials, String dsId, Long modelId) {
        Map<String, JSONObject> domains = new LinkedHashMap<>();
        Map<String, JSONObject> objectDocs = new LinkedHashMap<>();
        Map<String, JSONObject> relations = new LinkedHashMap<>();
        Map<String, JSONObject> actions = new LinkedHashMap<>();

        if (partials != null) {
            for (Map.Entry<String, String> entry : partials.entrySet()) {
                JSONObject fragment = JsonParseUtil.parseObjectOrNull(entry.getValue());
                if (fragment == null) {
                    log.warn("Skip unparsable worker fragment taskId={}, chars={}",
                            entry.getKey(), entry.getValue() == null ? 0 : entry.getValue().length());
                    continue;
                }
                absorbDomains(domains, fragment.getJSONArray("domains"));
                absorbObjectDocs(objectDocs, relations, actions, fragment);
                absorbMacroRelations(relations, fragment.getJSONArray("macroRelations"));
                absorbMacroRelations(relations, fragment.getJSONArray("relations"));
                absorbActions(actions, fragment.getJSONArray("macroActions"));
                absorbActions(actions, fragment.getJSONArray("actions"));
            }
        }

        JSONArray slimObjects = new JSONArray();
        for (JSONObject doc : objectDocs.values()) {
            JSONObject inner = doc.getJSONObject("object");
            if (inner != null) {
                slimObjects.add(toSlim(inner));
            }
        }

        JSONArray domainArr = toArray(domains);
        JSONArray relationArr = toArray(relations);
        JSONArray actionArr = toArray(actions);

        JSONObject root = new JSONObject(true);
        root.set("ontologyVersion", "1.0");
        root.set("metadata", defaultMetadata(dsId, modelId));
        root.set("domains", domainArr);
        root.set("objects", slimObjects);
        root.set("relations", relationArr);
        root.set("actions", actionArr);
        root.set("statistics", stats(domainArr, slimObjects, relationArr, actionArr));
        JSONArray docs = new JSONArray();
        docs.addAll(objectDocs.values());
        root.set("objectDocs", docs);
        return root;
    }

    public static String compactCatalog(JSONObject assembled) {
        JSONObject catalog = new JSONObject(true);
        catalog.set("domains", assembled.getJSONArray("domains"));
        catalog.set("objects", assembled.getJSONArray("objects"));
        catalog.set("relations", assembled.getJSONArray("relations"));
        catalog.set("actions", assembled.getJSONArray("actions"));
        catalog.set("statistics", assembled.getJSONObject("statistics"));
        return catalog.toString();
    }

    /**
     * ?? LLM ??????????????/????/?????????????I objectDocs??
     */
    public static void applyMacroOverlay(JSONObject assembled, JSONObject overlay) {
        if (assembled == null || overlay == null) {
            return;
        }
        JSONObject overlayMeta = overlay.getJSONObject("metadata");
        if (overlayMeta != null) {
            JSONObject meta = assembled.getJSONObject("metadata");
            if (meta == null) {
                assembled.set("metadata", overlayMeta);
            } else {
                copyIfPresent(overlayMeta, meta, "id", "name", "description");
                JSONObject db = overlayMeta.getJSONObject("database");
                if (db != null) {
                    meta.set("database", db);
                }
            }
        }
        mergeById(assembled, overlay, "domains", "id");
        mergeById(assembled, overlay, "objects", "id");
        if (overlay.getJSONArray("relations") != null && !overlay.getJSONArray("relations").isEmpty()) {
            assembled.set("relations", overlay.getJSONArray("relations"));
        }
        if (overlay.getJSONArray("actions") != null && !overlay.getJSONArray("actions").isEmpty()) {
            assembled.set("actions", overlay.getJSONArray("actions"));
        }
        JSONArray domains = assembled.getJSONArray("domains");
        JSONArray objects = assembled.getJSONArray("objects");
        JSONArray relations = assembled.getJSONArray("relations");
        JSONArray actions = assembled.getJSONArray("actions");
        assembled.set("statistics", stats(domains, objects, relations, actions));
    }

    private static void absorbDomains(Map<String, JSONObject> domains, JSONArray arr) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null || StrUtil.isBlank(item.getStr("id"))) {
                continue;
            }
            domains.putIfAbsent(item.getStr("id"), item);
        }
    }

    private static void absorbObjectDocs(Map<String, JSONObject> objectDocs,
                                         Map<String, JSONObject> relations,
                                         Map<String, JSONObject> actions,
                                         JSONObject fragment) {
        JSONArray docs = fragment.getJSONArray("objectDocs");
        if (docs != null) {
            for (int i = 0; i < docs.size(); i++) {
                putObjectDoc(objectDocs, relations, actions, docs.getJSONObject(i));
            }
        }
        JSONArray objects = fragment.getJSONArray("objects");
        if (objects == null) {
            return;
        }
        for (int i = 0; i < objects.size(); i++) {
            JSONObject item = objects.getJSONObject(i);
            if (item == null) {
                continue;
            }
            if (item.getJSONObject("object") != null) {
                putObjectDoc(objectDocs, relations, actions, item);
            } else if (item.getJSONArray("properties") != null) {
                JSONObject doc = new JSONObject(true);
                doc.set("ontologyVersion", "1.0");
                doc.set("object", item);
                doc.set("relations", new JSONArray());
                doc.set("actions", new JSONArray());
                putObjectDoc(objectDocs, relations, actions, doc);
            }
        }
    }

    private static void putObjectDoc(Map<String, JSONObject> objectDocs,
                                     Map<String, JSONObject> relations,
                                     Map<String, JSONObject> actions,
                                     JSONObject doc) {
        if (doc == null) {
            return;
        }
        JSONObject inner = doc.getJSONObject("object");
        if (inner == null || StrUtil.isBlank(inner.getStr("id"))) {
            return;
        }
        String id = inner.getStr("id");
        JSONObject existing = objectDocs.get(id);
        if (existing == null || propertyCount(doc) >= propertyCount(existing)) {
            objectDocs.put(id, doc);
        }
        absorbObjectScopedRelations(relations, id, doc.getJSONArray("relations"));
        absorbActions(actions, doc.getJSONArray("actions"));
    }

    private static int propertyCount(JSONObject doc) {
        JSONObject inner = doc.getJSONObject("object");
        if (inner == null || inner.getJSONArray("properties") == null) {
            return 0;
        }
        return inner.getJSONArray("properties").size();
    }

    private static void absorbObjectScopedRelations(Map<String, JSONObject> relations,
                                                    String sourceObjectId,
                                                    JSONArray arr) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null) {
                continue;
            }
            JSONObject macro = toMacroRelation(item, sourceObjectId);
            if (macro != null) {
                relations.putIfAbsent(macro.getStr("id"), macro);
            }
        }
    }

    private static JSONObject toMacroRelation(JSONObject item, String sourceObjectId) {
        JSONObject source = item.getJSONObject("source");
        JSONObject target = item.getJSONObject("target");
        if (target == null && item.getJSONObject("targetObject") != null) {
            target = item.getJSONObject("targetObject");
        }
        String targetId = target != null ? target.getStr("objectId") : null;
        String srcId = source != null ? source.getStr("objectId") : sourceObjectId;
        if (StrUtil.isBlank(srcId) || StrUtil.isBlank(targetId)) {
            return null;
        }
        JSONObject rel = new JSONObject(true);
        String id = item.getStr("id");
        if (StrUtil.isBlank(id)) {
            id = srcId + "_to_" + targetId;
        }
        rel.set("id", id);
        rel.set("type", "Relation");
        rel.set("name", item.getStr("name"));
        rel.set("description", item.getStr("description"));
        JSONObject src = new JSONObject();
        src.set("objectId", srcId);
        JSONObject tgt = new JSONObject();
        tgt.set("objectId", targetId);
        rel.set("source", src);
        rel.set("target", tgt);
        rel.set("cardinality", StrUtil.blankToDefault(item.getStr("cardinality"), "1:N"));
        if (item.getJSONObject("grounding") != null) {
            rel.set("grounding", item.getJSONObject("grounding"));
        }
        return rel;
    }

    private static void absorbMacroRelations(Map<String, JSONObject> relations, JSONArray arr) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            JSONObject macro = toMacroRelation(item, null);
            if (macro != null) {
                relations.putIfAbsent(macro.getStr("id"), macro);
            }
        }
    }

    private static void absorbActions(Map<String, JSONObject> actions, JSONArray arr) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject item = arr.getJSONObject(i);
            if (item == null) {
                continue;
            }
            String id = item.getStr("id");
            if (StrUtil.isBlank(id)) {
                id = "action_" + (actions.size() + 1);
                item.set("id", id);
            }
            item.set("type", "Action");
            actions.putIfAbsent(id, item);
        }
    }

    private static JSONObject toSlim(JSONObject obj) {
        JSONObject slim = new JSONObject(true);
        slim.set("id", obj.getStr("id"));
        slim.set("name", obj.getStr("name"));
        slim.set("type", "Object");
        slim.set("domainId", obj.getStr("domainId"));
        slim.set("description", obj.getStr("description"));
        String table = obj.getStr("table");
        if (StrUtil.isBlank(table)) {
            JSONObject grounding = obj.getJSONObject("grounding");
            if (grounding != null) {
                table = grounding.getStr("primaryTable");
            }
        }
        slim.set("table", table);
        return slim;
    }

    private static JSONObject defaultMetadata(String dsId, Long modelId) {
        JSONObject metadata = new JSONObject(true);
        metadata.set("id", dsId + "_ontology");
        metadata.set("name", "?????");
        JSONObject database = new JSONObject(true);
        database.set("dataSourceId", dsId);
        metadata.set("database", database);
        JSONObject provenance = new JSONObject(true);
        provenance.set("source", "AI_GENERATED");
        if (modelId != null) {
            provenance.set("modelId", String.valueOf(modelId));
        }
        provenance.set("status", "DRAFT");
        metadata.set("provenance", provenance);
        return metadata;
    }

    private static JSONObject stats(JSONArray domains, JSONArray objects, JSONArray relations, JSONArray actions) {
        JSONObject stats = new JSONObject(true);
        stats.set("domainCount", domains == null ? 0 : domains.size());
        stats.set("objectCount", objects == null ? 0 : objects.size());
        stats.set("relationCount", relations == null ? 0 : relations.size());
        stats.set("actionCount", actions == null ? 0 : actions.size());
        return stats;
    }

    private static JSONArray toArray(Map<String, JSONObject> map) {
        JSONArray arr = new JSONArray();
        arr.addAll(map.values());
        return arr;
    }

    private static void copyIfPresent(JSONObject from, JSONObject to, String... keys) {
        for (String key : keys) {
            if (StrUtil.isNotBlank(from.getStr(key))) {
                to.set(key, from.getStr(key));
            }
        }
    }

    private static void mergeById(JSONObject assembled, JSONObject overlay, String arrayKey, String idKey) {
        JSONArray overlayArr = overlay.getJSONArray(arrayKey);
        JSONArray baseArr = assembled.getJSONArray(arrayKey);
        if (overlayArr == null || overlayArr.isEmpty() || baseArr == null) {
            return;
        }
        Map<String, JSONObject> byId = new LinkedHashMap<>();
        for (int i = 0; i < baseArr.size(); i++) {
            JSONObject item = baseArr.getJSONObject(i);
            if (item != null && StrUtil.isNotBlank(item.getStr(idKey))) {
                byId.put(item.getStr(idKey), item);
            }
        }
        for (int i = 0; i < overlayArr.size(); i++) {
            JSONObject item = overlayArr.getJSONObject(i);
            if (item == null || StrUtil.isBlank(item.getStr(idKey))) {
                continue;
            }
            String id = item.getStr(idKey);
            JSONObject exist = byId.get(id);
            if (exist == null) {
                byId.put(id, item);
            } else {
                copyIfPresent(item, exist, "name", "description", "domainId", "table");
            }
        }
        JSONArray merged = new JSONArray();
        merged.addAll(byId.values());
        assembled.set(arrayKey, merged);
    }
}
