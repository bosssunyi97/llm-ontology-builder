package com.cmict.ontology.app.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.dbapi.service.ISqlExecutingService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.ontology.app.config.OntologyAppProperties;
import com.cmict.ontology.app.model.dto.OntologyAppObjectsDTO;
import com.cmict.ontology.app.model.dto.OntologyAppSqlDTO;
import com.cmict.ontology.app.model.vo.OntologyAppObjectItemVO;
import com.cmict.ontology.app.model.vo.OntologyAppObjectsVO;
import com.cmict.ontology.app.model.vo.OntologyAppSqlVO;
import com.cmict.ontology.app.service.IOntologyAppService;
import com.cmict.ontology.app.support.OntologyAppTokenService;
import com.cmict.ontology.app.support.OntologyConnectorPackager;
import com.cmict.ontology.app.support.OntologySqlGuard;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.ontology.entity.OntologyMacro;
import com.cmict.ontology.entity.OntologyObject;
import com.cmict.ontology.mapper.OntologyMacroMapper;
import com.cmict.ontology.mapper.OntologyObjectMapper;
import com.cmict.ontology.support.OntologyMacroResolver;
import com.cmict.ontology.model.vo.OntologyObjectVO;
import com.cmict.ontology.service.IOntologyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class OntologyAppServiceImpl implements IOntologyAppService {

    private final OntologyMacroMapper macroMapper;
    private final OntologyObjectMapper objectMapper;
    private final IOntologyService ontologyService;
    private final IDataSourceService dataSourceService;
    private final ISqlExecutingService sqlExecutingService;
    private final OntologyAppTokenService tokenService;
    private final OntologyAppProperties properties;
    private final OntologyMacroResolver macroResolver;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public byte[] buildConnectorZip(String dsId, String publicBaseUrl) {
        OntologyMacro macro = requirePublished(dsId);
        DataSource ds = dataSourceService.getById(dsId);
        String dsName = ds == null ? null : ds.getDsName();
        String token = ensureConnectorToken(macro);
        return OntologyConnectorPackager.zip(macro, dsName, token, publicBaseUrl);
    }

    @Override
    public String connectorFileName(String dsId) {
        return OntologyConnectorPackager.fileName(requirePublished(dsId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void rotateCredential(String dsId) {
        OntologyMacro macro = requirePublished(dsId);
        persistToken(macro, tokenService.createToken(macro.getDsId()));
    }

    @Override
    public OntologyAppObjectsVO getObjects(String authorization, OntologyAppObjectsDTO dto) {
        String dsId = tokenService.requireDsId(authorization, dto.getDsId());
        OntologyMacro macro = requirePublished(dsId);
        tokenService.verify(macro, authorization);

        List<String> codes = dto.getObjectCodes().stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .toList();
        if (codes.isEmpty()) {
            throw new ParamErrorException("对象编码不能为空");
        }
        if (codes.size() > properties.getMaxObjects()) {
            throw new ParamErrorException("单次最多获取 " + properties.getMaxObjects() + " 个对象");
        }

        OntologyAppObjectsVO vo = new OntologyAppObjectsVO();
        vo.setDsId(dsId);
        vo.setOntologyName(macro.getOntologyName());
        vo.setPublished(true);
        List<OntologyAppObjectItemVO> items = new ArrayList<>();
        for (String code : codes) {
            OntologyObjectVO object = ontologyService.getObject(dsId, code);
            OntologyAppObjectItemVO item = new OntologyAppObjectItemVO();
            item.setObjectCode(object.getObjectCode());
            item.setObjectName(object.getObjectName());
            item.setDomainId(object.getDomainId());
            item.setObjectJson(object.getObjectJson());
            items.add(item);
        }
        vo.setObjects(items);
        return vo;
    }

    @Override
    public OntologyAppSqlVO executeSql(String authorization, OntologyAppSqlDTO dto) {
        String dsId = tokenService.requireDsId(authorization, dto.getDsId());
        OntologyMacro macro = requirePublished(dsId);
        tokenService.verify(macro, authorization);

        String sql = OntologySqlGuard.clean(dto.getSql());
        OntologySqlGuard.assertSelect(sql);
        List<OntologyObject> objectRows = objectMapper.selectList(new LambdaQueryWrapper<OntologyObject>()
                .eq(OntologyObject::getDsId, dsId)
                .select(OntologyObject::getObjectJson));
        List<String> objectJsons = objectRows == null ? List.of() : objectRows.stream()
                .map(OntologyObject::getObjectJson)
                .toList();
        OntologySqlGuard.assertTablesAllowed(sql, macro, objectJsons);

        int maxRows = resolveMaxRows(dto.getMaxRows());
        String executed = OntologySqlGuard.wrapLimit(sql, maxRows + 1);
        long start = System.currentTimeMillis();
        List<Map<String, Object>> list;
        try {
            list = sqlExecutingService.queryList(dsId, executed, Collections.emptyMap(), false);
        } catch (Exception e) {
            log.warn("ontology app sql failed dsId={} cost={}ms sql={}", dsId,
                    System.currentTimeMillis() - start, abbreviate(sql));
            throw new ParamErrorException("SQL 执行失败：" + e.getMessage());
        }
        if (list == null) {
            list = Collections.emptyList();
        }
        boolean truncated = list.size() > maxRows;
        if (truncated) {
            list = list.subList(0, maxRows);
        }

        Set<String> columns = new LinkedHashSet<>();
        for (Map<String, Object> row : list) {
            if (row != null) {
                columns.addAll(row.keySet());
            }
        }
        List<String> columnList = new ArrayList<>(columns);
        List<List<Object>> rows = new ArrayList<>();
        for (Map<String, Object> row : list) {
            List<Object> values = new ArrayList<>();
            for (String col : columnList) {
                values.add(row == null ? null : row.get(col));
            }
            rows.add(values);
        }

        OntologyAppSqlVO vo = new OntologyAppSqlVO();
        vo.setColumns(columnList);
        vo.setRows(rows);
        vo.setRowCount(rows.size());
        vo.setTruncated(truncated);
        log.info("ontology app sql dsId={} rows={} truncated={} cost={}ms sql={}",
                dsId, rows.size(), truncated, System.currentTimeMillis() - start, abbreviate(sql));
        return vo;
    }

    @Override
    public Object handleMcp(String authorization, Map<String, Object> rpc) {
        if (rpc == null) {
            rpc = Collections.emptyMap();
        }
        Object id = rpc.get("id");
        String method = String.valueOf(rpc.getOrDefault("method", ""));
        Map<String, Object> result;
        if ("initialize".equals(method)) {
            result = initializeResult();
        } else if ("tools/list".equals(method) || "list_tools".equals(method)) {
            result = Map.of("tools", List.of(getObjectsTool(), executeSqlTool()));
        } else if ("tools/call".equals(method) || "call_tool".equals(method)) {
            result = callTool(authorization, asMap(rpc.get("params")));
        } else if ("ping".equals(method) || "notifications/initialized".equals(method)) {
            result = Collections.emptyMap();
        } else {
            return jsonRpcError(id, -32601, "不支持的 MCP 方法：" + method);
        }
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("result", result);
        return response;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> callTool(String authorization, Map<String, Object> params) {
        String name = String.valueOf(params.getOrDefault("name", ""));
        Map<String, Object> arguments = asMap(params.get("arguments"));
        try {
            if ("get_objects".equals(name)) {
                OntologyAppObjectsDTO dto = new OntologyAppObjectsDTO();
                dto.setDsId(str(arguments.get("dsId")));
                Object codes = arguments.get("objectCodes");
                if (codes instanceof List<?> list) {
                    dto.setObjectCodes(list.stream().map(String::valueOf).toList());
                }
                OntologyAppObjectsVO vo = getObjects(authorization, dto);
                return toolText(JSONUtil.toJsonPrettyStr(vo));
            }
            if ("execute_sql".equals(name)) {
                OntologyAppSqlDTO dto = new OntologyAppSqlDTO();
                dto.setDsId(str(arguments.get("dsId")));
                dto.setSql(str(arguments.get("sql")));
                if (arguments.get("maxRows") != null) {
                    dto.setMaxRows(Integer.parseInt(String.valueOf(arguments.get("maxRows"))));
                }
                OntologyAppSqlVO vo = executeSql(authorization, dto);
                return toolText(JSONUtil.toJsonPrettyStr(vo));
            }
            throw new ParamErrorException("未知工具：" + name);
        } catch (ParamErrorException e) {
            return toolText("ERROR: " + e.getMessage());
        }
    }

    private Map<String, Object> initializeResult() {
        Map<String, Object> server = new LinkedHashMap<>();
        server.put("name", "ontology-app");
        server.put("version", "1.0");
        return Map.of(
                "protocolVersion", "2024-11-05",
                "capabilities", Map.of("tools", Map.of()),
                "serverInfo", server
        );
    }

    private Map<String, Object> getObjectsTool() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("required", List.of("dsId", "objectCodes"));
        schema.put("properties", Map.of(
                "dsId", Map.of("type", "string", "description", "数据源ID"),
                "objectCodes", Map.of("type", "array", "items", Map.of("type", "string"), "description", "对象编码")
        ));
        return Map.of(
                "name", "get_objects",
                "description", "批量获取已发布本体的对象级明细（字段、口径、主表）",
                "inputSchema", schema
        );
    }

    private Map<String, Object> executeSqlTool() {
        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put("type", "object");
        schema.put("required", List.of("dsId", "sql"));
        schema.put("properties", Map.of(
                "dsId", Map.of("type", "string", "description", "数据源ID"),
                "sql", Map.of("type", "string", "description", "只读 SELECT"),
                "maxRows", Map.of("type", "integer", "description", "最大行数，默认200")
        ));
        return Map.of(
                "name", "execute_sql",
                "description", "在已发布本体绑定的数据源上执行只读 SQL",
                "inputSchema", schema
        );
    }

    private Map<String, Object> toolText(String text) {
        return Map.of("content", List.of(Map.of("type", "text", "text", text)));
    }

    private Map<String, Object> jsonRpcError(Object id, int code, String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("jsonrpc", "2.0");
        response.put("id", id);
        response.put("error", Map.of("code", code, "message", message));
        return response;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return Collections.emptyMap();
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String ensureConnectorToken(OntologyMacro macro) {
        if (StrUtil.isNotBlank(macro.getConnectorToken())) {
            return macro.getConnectorToken();
        }
        String token = tokenService.legacyToken(macro);
        if (StrUtil.isBlank(token)) {
            token = tokenService.createToken(macro.getDsId());
        }
        return persistToken(macro, token);
    }

    private String persistToken(OntologyMacro macro, String token) {
        Date now = new Date();
        macroMapper.update(null, new LambdaUpdateWrapper<OntologyMacro>()
                .eq(OntologyMacro::getId, macro.getId())
                .set(OntologyMacro::getConnectorToken, token)
                .set(OntologyMacro::getUpdateTime, now)
                .set(OntologyMacro::getModifier, AuthInfoUtil.getNickName()));
        macro.setConnectorToken(token);
        return token;
    }

    private OntologyMacro requirePublished(String dsId) {
        if (StrUtil.isBlank(dsId)) {
            throw new ParamErrorException("数据源ID不能为空");
        }
        OntologyMacro macro = macroResolver.findActive(dsId);
        if (macro == null) {
            throw new ParamErrorException("该数据源尚未构建本体");
        }
        if (macro.getPublished() == null || macro.getPublished() != 1) {
            throw new ParamErrorException("该本体尚未发布");
        }
        return macro;
    }

    private int resolveMaxRows(Integer requested) {
        int value = requested == null ? properties.getDefaultMaxRows() : requested;
        if (value <= 0) {
            value = properties.getDefaultMaxRows();
        }
        return Math.min(value, properties.getHardMaxRows());
    }

    private String abbreviate(String sql) {
        if (sql == null) {
            return "";
        }
        return sql.length() > 200 ? sql.substring(0, 200) + "..." : sql;
    }
}
