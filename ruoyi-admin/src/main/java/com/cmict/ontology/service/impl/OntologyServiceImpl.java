package com.cmict.ontology.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.ontology.entity.OntologyMacro;
import com.cmict.ontology.entity.OntologyObject;
import com.cmict.ontology.mapper.OntologyMacroMapper;
import com.cmict.ontology.mapper.OntologyObjectMapper;
import com.cmict.ontology.model.dto.OntologyDeleteDTO;
import com.cmict.ontology.model.dto.OntologyObjectUpdateDTO;
import com.cmict.ontology.model.dto.OntologyPublishDTO;
import com.cmict.ontology.model.vo.OntologyDetailVO;
import com.cmict.ontology.model.vo.OntologyExistsVO;
import com.cmict.ontology.model.vo.OntologyObjectVO;
import com.cmict.ontology.model.vo.OntologyPublishedVO;
import com.cmict.ontology.service.IOntologyChatTraceService;
import com.cmict.ontology.service.IOntologyService;
import com.cmict.ontology.support.OntologyMacroResolver;
import com.cmict.ontology.util.JsonParseUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OntologyServiceImpl implements IOntologyService {

    private final OntologyMacroMapper macroMapper;
    private final OntologyObjectMapper objectMapper;
    private final IDataSourceService dataSourceService;
    private final IOntologyChatTraceService chatTraceService;
    private final OntologyMacroResolver macroResolver;

    @Override
    public OntologyExistsVO exists(String dsId) {
        OntologyMacro macro = macroResolver.findActive(dsId);
        OntologyExistsVO vo = new OntologyExistsVO();
        if (macro == null) {
            vo.setExists(false);
            return vo;
        }
        vo.setExists(true);
        vo.setMacroId(macro.getId());
        vo.setOntologyName(macro.getOntologyName());
        vo.setPublished(macro.getPublished() == null ? 0 : macro.getPublished());
        vo.setPublishTime(macro.getPublishTime());
        vo.setUpdateTime(macro.getUpdateTime());
        return vo;
    }

    @Override
    public OntologyDetailVO getDetail(String dsId) {
        OntologyMacro macro = requireMacro(dsId);
        OntologyDetailVO vo = new OntologyDetailVO();
        vo.setMacroId(macro.getId());
        vo.setDsId(macro.getDsId());
        vo.setOntologyName(macro.getOntologyName());
        vo.setOntologyVersion(macro.getOntologyVersion());
        vo.setModelId(macro.getModelId());
        vo.setStatus(macro.getStatus());
        vo.setPublished(macro.getPublished() == null ? 0 : macro.getPublished());
        vo.setPublishTime(macro.getPublishTime());
        vo.setObjectCount(macro.getObjectCount());
        vo.setRelationCount(macro.getRelationCount());
        vo.setActionCount(macro.getActionCount());
        vo.setDomainCount(macro.getDomainCount());
        vo.setOntologyJson(macro.getOntologyJson());
        vo.setCreateTime(macro.getCreateTime());
        vo.setUpdateTime(macro.getUpdateTime());
        return vo;
    }

    @Override
    public Object getMacroJson(String dsId) {
        OntologyMacro macro = macroResolver.findActive(dsId);
        if (macro == null || StrUtil.isBlank(macro.getOntologyJson())) {
            return null;
        }
        return JSONUtil.parse(macro.getOntologyJson());
    }

    @Override
    public OntologyObjectVO getObject(String dsId, String objectCode) {
        OntologyMacro macro = requireMacro(dsId);
        OntologyObject row = objectMapper.selectByDsAndCode(dsId, objectCode);
        OntologyObjectVO vo = new OntologyObjectVO();
        vo.setDsId(dsId);
        vo.setMacroId(macro.getId());
        vo.setObjectCode(objectCode);
        if (row != null) {
            vo.setId(row.getId());
            vo.setObjectName(row.getObjectName());
            vo.setDomainId(row.getDomainId());
            if (StrUtil.isNotBlank(row.getObjectJson())) {
                vo.setObjectJson(JSONUtil.parse(row.getObjectJson()));
            }
            return vo;
        }
        JSONObject slim = findSlimObject(macro, objectCode);
        if (slim == null) {
            throw new ParamErrorException("对象不存在：" + objectCode);
        }
        vo.setObjectName(slim.getStr("name"));
        vo.setDomainId(slim.getStr("domainId"));
        vo.setObjectJson(synthesizeObjectDoc(slim));
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateObject(OntologyObjectUpdateDTO dto) {
        OntologyMacro macro = requireMacro(dto.getDsId());
        JSONObject doc = dto.getObjectJson() instanceof JSONObject jo
                ? jo
                : JSONUtil.parseObj(JSONUtil.toJsonStr(dto.getObjectJson()));
        JSONObject inner = doc.getJSONObject("object");
        if (inner == null) {
            throw new ParamErrorException("对象本体缺少 object 节点");
        }
        inner.set("id", dto.getObjectCode());
        inner.set("type", "Object");

        OntologyObject existing = objectMapper.selectByDsAndCode(dto.getDsId(), dto.getObjectCode());
        Date now = new Date();
        OntologyObject row = existing != null ? existing : new OntologyObject();
        if (existing == null) {
            row.createDefaultInfo();
            row.setMacroId(macro.getId());
            row.setDsId(dto.getDsId());
            row.setObjectCode(dto.getObjectCode());
            row.setCreateTime(now);
        }
        row.setObjectName(inner.getStr("name"));
        row.setDomainId(inner.getStr("domainId"));
        row.setObjectJson(doc.toString());
        row.setUpdateTime(now);
        if (existing == null) {
            objectMapper.insert(row);
        } else {
            objectMapper.updateById(row);
        }
        syncMacroSlimObject(macro, inner);
        return true;
    }

    private JSONObject findSlimObject(OntologyMacro macro, String objectCode) {
        if (macro == null || StrUtil.isBlank(macro.getOntologyJson())) {
            return null;
        }
        JSONObject root = JSONUtil.parseObj(macro.getOntologyJson());
        JSONArray objects = root.getJSONArray("objects");
        if (objects == null) {
            return null;
        }
        for (int i = 0; i < objects.size(); i++) {
            JSONObject item = objects.getJSONObject(i);
            if (item != null && objectCode.equals(item.getStr("id"))) {
                return item;
            }
        }
        return null;
    }

    private void syncMacroSlimObject(OntologyMacro macro, JSONObject inner) {
        JSONObject root = JSONUtil.parseObj(macro.getOntologyJson());
        JSONArray objects = root.getJSONArray("objects");
        if (objects == null) {
            return;
        }
        String code = inner.getStr("id");
        for (int i = 0; i < objects.size(); i++) {
            JSONObject slim = objects.getJSONObject(i);
            if (slim == null || !code.equals(slim.getStr("id"))) {
                continue;
            }
            slim.set("name", inner.getStr("name"));
            slim.set("description", inner.getStr("description"));
            slim.set("domainId", inner.getStr("domainId"));
            String table = inner.getStr("table");
            JSONObject grounding = inner.getJSONObject("grounding");
            if (StrUtil.isBlank(table) && grounding != null) {
                table = grounding.getStr("primaryTable");
            }
            slim.set("table", table);
            objects.set(i, slim);
            break;
        }
        macro.setOntologyJson(root.toString());
        macro.setUpdateTime(new Date());
        macroMapper.updateById(macro);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteByDsId(OntologyDeleteDTO dto) {
        objectMapper.physicalDeleteByDsId(dto.getDsId());
        macroMapper.physicalDeleteByDsId(dto.getDsId());
        // 保留「开始分析」结论，删除后仍可直接「确认生成本体」；仅清理生成阶段步骤
        chatTraceService.resetAfterOntologyDeleted(dto.getDsId());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean publish(OntologyPublishDTO dto) {
        OntologyMacro macro = requireMacro(dto.getDsId());
        Date now = new Date();
        return macroMapper.update(null, new LambdaUpdateWrapper<OntologyMacro>()
                .eq(OntologyMacro::getId, macro.getId())
                .set(OntologyMacro::getPublished, 1)
                .set(OntologyMacro::getPublishTime, now)
                .set(OntologyMacro::getUpdateTime, now)
                .set(OntologyMacro::getModifier, AuthInfoUtil.getNickName())) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean unpublish(OntologyPublishDTO dto) {
        OntologyMacro macro = requireMacro(dto.getDsId());
        if (macro.getPublished() == null || macro.getPublished() == 0) {
            return true;
        }
        Date now = new Date();
        return macroMapper.update(null, new LambdaUpdateWrapper<OntologyMacro>()
                .eq(OntologyMacro::getId, macro.getId())
                .set(OntologyMacro::getPublished, 0)
                .set(OntologyMacro::getPublishTime, null)
                .set(OntologyMacro::getUpdateTime, now)
                .set(OntologyMacro::getModifier, AuthInfoUtil.getNickName())) > 0;
    }

    @Override
    public List<OntologyPublishedVO> listPublished() {
        List<OntologyMacro> rows = macroMapper.selectList(new LambdaQueryWrapper<OntologyMacro>()
                .eq(OntologyMacro::getPublished, 1)
                .select(
                        OntologyMacro::getId,
                        OntologyMacro::getDsId,
                        OntologyMacro::getOntologyName,
                        OntologyMacro::getOntologyVersion,
                        OntologyMacro::getObjectCount,
                        OntologyMacro::getRelationCount,
                        OntologyMacro::getActionCount,
                        OntologyMacro::getDomainCount,
                        OntologyMacro::getPublished,
                        OntologyMacro::getPublishTime,
                        OntologyMacro::getUpdateTime
                )
                .orderByDesc(OntologyMacro::getPublishTime)
                .orderByDesc(OntologyMacro::getUpdateTime));
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> dsIds = rows.stream()
                .map(OntologyMacro::getDsId)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        Map<String, DataSource> dsMap = dsIds.isEmpty()
                ? Collections.emptyMap()
                : dataSourceService.listByIds(dsIds).stream()
                .collect(Collectors.toMap(DataSource::getId, Function.identity(), (a, b) -> a));

        List<OntologyPublishedVO> result = new ArrayList<>(rows.size());
        for (OntologyMacro row : rows) {
            OntologyPublishedVO vo = new OntologyPublishedVO();
            vo.setMacroId(row.getId());
            vo.setDsId(row.getDsId());
            vo.setOntologyName(row.getOntologyName());
            vo.setOntologyVersion(row.getOntologyVersion());
            vo.setObjectCount(row.getObjectCount());
            vo.setRelationCount(row.getRelationCount());
            vo.setActionCount(row.getActionCount());
            vo.setDomainCount(row.getDomainCount());
            vo.setPublished(row.getPublished());
            vo.setPublishTime(row.getPublishTime());
            vo.setUpdateTime(row.getUpdateTime());
            DataSource ds = dsMap.get(row.getDsId());
            if (ds != null) {
                vo.setDsName(ds.getDsName());
                vo.setDbType(ds.getDbType());
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String persistGeneratedOntology(String dsId, Long modelId, String ontologyJson) {
        JSONObject root = JsonParseUtil.parseObject(ontologyJson);
        normalizeAndValidateMacro(root, dsId, modelId);

        JSONArray domains = root.getJSONArray("domains");
        JSONArray objects = root.getJSONArray("objects");
        JSONArray relations = root.getJSONArray("relations");
        JSONArray actions = root.getJSONArray("actions");
        JSONArray objectDocs = root.getJSONArray("objectDocs");

        // 宏观表只存标准宏观字段（不含 objectDocs）
        JSONObject macroJson = new JSONObject(true);
        macroJson.set("ontologyVersion", root.getStr("ontologyVersion", "1.0"));
        macroJson.set("metadata", root.getJSONObject("metadata"));
        macroJson.set("domains", domains);
        macroJson.set("objects", objects);
        macroJson.set("relations", relations);
        macroJson.set("actions", actions);
        if (root.getJSONObject("statistics") != null) {
            macroJson.set("statistics", root.getJSONObject("statistics"));
        } else {
            JSONObject stats = new JSONObject();
            stats.set("domainCount", domains != null ? domains.size() : 0);
            stats.set("objectCount", objects != null ? objects.size() : 0);
            stats.set("relationCount", relations != null ? relations.size() : 0);
            stats.set("actionCount", actions != null ? actions.size() : 0);
            macroJson.set("statistics", stats);
        }

        String version = macroJson.getStr("ontologyVersion", "1.0");
        JSONObject metadata = macroJson.getJSONObject("metadata");
        String name = metadata != null ? metadata.getStr("name") : null;
        if (StrUtil.isBlank(name)) {
            DataSource ds = dataSourceService.getById(dsId);
            name = ds != null ? ds.getDsName() + " 本体" : "本体";
        }

        String operator = AuthInfoUtil.getNickName();
        Date now = new Date();

        OntologyMacro macro = new OntologyMacro();
        macro.createDefaultInfo();
        macro.setDsId(dsId);
        macro.setOntologyName(name);
        macro.setOntologyVersion(version);
        macro.setOntologyJson(macroJson.toString());
        macro.setModelId(modelId);
        macro.setStatus("CONFIRMED");
        macro.setPublished(0);
        macro.setPublishTime(null);
        macro.setDomainCount(domains != null ? domains.size() : 0);
        macro.setObjectCount(objects != null ? objects.size() : 0);
        macro.setRelationCount(relations != null ? relations.size() : 0);
        macro.setActionCount(actions != null ? actions.size() : 0);
        macro.setCreator(operator);
        macro.setModifier(operator);
        macro.setCreateTime(now);
        macro.setUpdateTime(now);
        macroMapper.insert(macro);

        Map<String, JSONObject> docByCode = new LinkedHashMap<>();
        if (objectDocs != null) {
            for (int i = 0; i < objectDocs.size(); i++) {
                JSONObject doc = objectDocs.getJSONObject(i);
                if (doc == null) {
                    continue;
                }
                JSONObject obj = doc.getJSONObject("object");
                if (obj == null || StrUtil.isBlank(obj.getStr("id"))) {
                    continue;
                }
                docByCode.put(obj.getStr("id"), doc);
            }
        }

        // 若缺 objectDocs，用宏观 objects 兜底生成最小对象级文档
        if (objects != null) {
            for (int i = 0; i < objects.size(); i++) {
                JSONObject slim = objects.getJSONObject(i);
                if (slim == null || StrUtil.isBlank(slim.getStr("id"))) {
                    continue;
                }
                String code = slim.getStr("id");
                JSONObject doc = docByCode.get(code);
                if (doc == null) {
                    doc = synthesizeObjectDoc(slim);
                }
                OntologyObject row = new OntologyObject();
                row.createDefaultInfo();
                row.setMacroId(macro.getId());
                row.setDsId(dsId);
                row.setObjectCode(code);
                row.setObjectName(slim.getStr("name"));
                row.setDomainId(slim.getStr("domainId"));
                row.setObjectJson(doc.toString());
                row.setCreateTime(now);
                row.setUpdateTime(now);
                objectMapper.insert(row);
            }
        }
        return macro.getId();
    }

    private void normalizeAndValidateMacro(JSONObject root, String dsId, Long modelId) {
        if (root == null) {
            throw new ParamErrorException("本体 JSON 为空");
        }
        if (StrUtil.isBlank(root.getStr("ontologyVersion"))) {
            root.set("ontologyVersion", "1.0");
        }
        JSONObject metadata = root.getJSONObject("metadata");
        if (metadata == null) {
            metadata = new JSONObject();
            root.set("metadata", metadata);
        }
        DataSource ds = dataSourceService.getById(dsId);
        if (StrUtil.isBlank(metadata.getStr("id"))) {
            metadata.set("id", dsId + "_ontology");
        }
        if (StrUtil.isBlank(metadata.getStr("name")) && ds != null) {
            metadata.set("name", ds.getDsName() + " 本体");
        }
        JSONObject database = metadata.getJSONObject("database");
        if (database == null) {
            database = new JSONObject();
            metadata.set("database", database);
        }
        database.set("dataSourceId", dsId);
        if (StrUtil.isBlank(database.getStr("type")) && ds != null) {
            database.set("type", ds.getDbType());
        }
        if (StrUtil.isBlank(database.getStr("schema")) && ds != null) {
            database.set("schema", dsId);
        }
        JSONObject provenance = metadata.getJSONObject("provenance");
        if (provenance == null) {
            provenance = new JSONObject();
            metadata.set("provenance", provenance);
        }
        if (StrUtil.isBlank(provenance.getStr("source"))) {
            provenance.set("source", "AI_GENERATED");
        }
        if (modelId != null) {
            provenance.set("modelId", String.valueOf(modelId));
        }
        if (StrUtil.isBlank(provenance.getStr("status"))) {
            provenance.set("status", "DRAFT");
        }

        if (root.getJSONArray("domains") == null) {
            root.set("domains", new JSONArray());
        }
        if (root.getJSONArray("objects") == null) {
            root.set("objects", new JSONArray());
        }
        if (root.getJSONArray("relations") == null) {
            root.set("relations", new JSONArray());
        }
        if (root.getJSONArray("actions") == null) {
            root.set("actions", new JSONArray());
        }

        // 兼容：Worker 旧格式 objects 带 properties → 抽成 objectDocs
        ensureObjectDocs(root);
    }

    private void ensureObjectDocs(JSONObject root) {
        JSONArray objectDocs = root.getJSONArray("objectDocs");
        if (objectDocs != null && !objectDocs.isEmpty()) {
            return;
        }
        objectDocs = new JSONArray();
        JSONArray objects = root.getJSONArray("objects");
        if (objects == null) {
            root.set("objectDocs", objectDocs);
            return;
        }
        JSONArray slimObjects = new JSONArray();
        for (int i = 0; i < objects.size(); i++) {
            JSONObject item = objects.getJSONObject(i);
            if (item == null) {
                continue;
            }
            // 已是完整 object 文档外壳
            if (item.getJSONObject("object") != null) {
                objectDocs.add(item);
                JSONObject inner = item.getJSONObject("object");
                slimObjects.add(toSlimObject(inner));
                continue;
            }
            // 对象上直接挂了 properties → 视为微观文档
            if (item.getJSONArray("properties") != null) {
                JSONObject doc = new JSONObject(true);
                doc.set("ontologyVersion", "1.0");
                doc.set("object", item);
                doc.set("relations", new JSONArray());
                doc.set("actions", new JSONArray());
                objectDocs.add(doc);
                slimObjects.add(toSlimObject(item));
            } else {
                slimObjects.add(toSlimObject(item));
                objectDocs.add(synthesizeObjectDoc(item));
            }
        }
        root.set("objects", slimObjects);
        root.set("objectDocs", objectDocs);
    }

    private JSONObject toSlimObject(JSONObject obj) {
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

    private JSONObject synthesizeObjectDoc(JSONObject slim) {
        JSONObject object = new JSONObject(true);
        object.set("id", slim.getStr("id"));
        object.set("type", "Object");
        object.set("name", slim.getStr("name"));
        object.set("domainId", slim.getStr("domainId"));
        object.set("description", slim.getStr("description"));
        JSONObject grounding = new JSONObject(true);
        grounding.set("schema", "");
        grounding.set("primaryTable", slim.getStr("table"));
        object.set("grounding", grounding);
        object.set("properties", new JSONArray());
        JSONObject doc = new JSONObject(true);
        doc.set("ontologyVersion", "1.0");
        doc.set("object", object);
        doc.set("relations", new JSONArray());
        doc.set("actions", new JSONArray());
        return doc;
    }

    private OntologyMacro requireMacro(String dsId) {
        OntologyMacro macro = macroResolver.findActive(dsId);
        if (macro == null) {
            throw new ParamErrorException("该数据源尚未构建本体");
        }
        return macro;
    }
}
