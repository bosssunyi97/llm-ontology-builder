package com.cmict.ontology.app;

import com.cmict.common.annotation.Anonymous;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.ontology.app.model.dto.OntologyAppCredentialDTO;
import com.cmict.ontology.app.model.dto.OntologyAppObjectsDTO;
import com.cmict.ontology.app.model.dto.OntologyAppSqlDTO;
import com.cmict.ontology.app.model.vo.OntologyAppObjectsVO;
import com.cmict.ontology.app.model.vo.OntologyAppSqlVO;
import com.cmict.ontology.app.service.IOntologyAppService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Tag(name = "本体应用开放接口")
@RestController
@RequestMapping("/ontology/app")
@RequiredArgsConstructor
public class OntologyAppController {

    private final IOntologyAppService ontologyAppService;

    @Operation(summary = "生成连接器安装包")
    @GetMapping("/connector")
    public void downloadConnector(@RequestParam String dsId,
                                  @RequestParam String publicBaseUrl,
                                  HttpServletResponse response) throws Exception {
        byte[] zip = ontologyAppService.buildConnectorZip(dsId, normalizePublicBaseUrl(publicBaseUrl));
        String fileName = ontologyAppService.connectorFileName(dsId);
        String encoded = URLEncoder.encode(fileName, StandardCharsets.UTF_8).replace("+", "%20");
        response.setContentType("application/zip");
        response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encoded);
        response.setHeader("download-filename", encoded);
        response.setContentLength(zip.length);
        response.getOutputStream().write(zip);
        response.getOutputStream().flush();
    }

    @Operation(summary = "更新连接器凭证")
    @PostMapping("/credential")
    public HttpResult<Void> rotateCredential(@Valid @RequestBody OntologyAppCredentialDTO dto) {
        ontologyAppService.rotateCredential(dto.getDsId());
        return HttpResult.success();
    }

    @Anonymous
    @Operation(summary = "批量获取对象明细")
    @PostMapping("/objects")
    public HttpResult<OntologyAppObjectsVO> objects(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Ontology-Token", required = false) String ontologyToken,
            @Valid @RequestBody OntologyAppObjectsDTO dto) {
        return HttpResult.success(ontologyAppService.getObjects(firstToken(authorization, ontologyToken), dto));
    }

    @Anonymous
    @Operation(summary = "执行只读SQL")
    @PostMapping("/sql")
    public HttpResult<OntologyAppSqlVO> sql(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Ontology-Token", required = false) String ontologyToken,
            @Valid @RequestBody OntologyAppSqlDTO dto) {
        return HttpResult.success(ontologyAppService.executeSql(firstToken(authorization, ontologyToken), dto));
    }

    @Anonymous
    @Operation(summary = "MCP JSON-RPC 入口")
    @PostMapping("/mcp")
    public Object mcp(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Ontology-Token", required = false) String ontologyToken,
            @RequestBody(required = false) Map<String, Object> rpc) {
        return ontologyAppService.handleMcp(firstToken(authorization, ontologyToken), rpc);
    }

    private String firstToken(String authorization, String ontologyToken) {
        return authorization != null && !authorization.isBlank() ? authorization : ontologyToken;
    }

    private String normalizePublicBaseUrl(String publicBaseUrl) {
        if (publicBaseUrl == null || publicBaseUrl.isBlank()) {
            throw new ParamErrorException("平台访问地址不能为空");
        }
        String url = publicBaseUrl.trim();
        if (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        String lower = url.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new ParamErrorException("平台访问地址必须以 http:// 或 https:// 开头");
        }
        return url;
    }
}
