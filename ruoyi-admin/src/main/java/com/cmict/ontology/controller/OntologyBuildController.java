package com.cmict.ontology.controller;

import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.ontology.model.dto.OntologyAnalyzeDTO;
import com.cmict.ontology.model.dto.OntologyGenerateDTO;
import com.cmict.ontology.model.dto.OntologyObjectReanalyzeDTO;
import com.cmict.ontology.model.vo.OntologyBuildMaterialVO;
import com.cmict.ontology.model.vo.OntologyChatSessionVO;
import com.cmict.ontology.model.vo.SchemaReadyVO;
import com.cmict.ontology.service.IOntologyBuildService;
import com.cmict.ontology.service.IOntologyMaterialService;
import com.cmict.ontology.service.OntologyObjectReanalyzeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Tag(name = "本体构建")
@RestController
@RequestMapping("/ontology/build")
@RequiredArgsConstructor
public class OntologyBuildController extends BaseController {

    private final IOntologyBuildService ontologyBuildService;
    private final IOntologyMaterialService ontologyMaterialService;
    private final OntologyObjectReanalyzeService ontologyObjectReanalyzeService;

    @Operation(summary = "检查 Schema 是否就绪")
    @GetMapping("/schema-ready")
    public HttpResult<SchemaReadyVO> schemaReady(@RequestParam String dsId) {
        return HttpResult.success(ontologyBuildService.checkSchemaReady(dsId));
    }

    @Operation(summary = "获取构建会话（分析上下文+步骤轨迹）")
    @GetMapping("/session")
    public HttpResult<OntologyChatSessionVO> session(@RequestParam String dsId) {
        return HttpResult.success(ontologyBuildService.getSession(dsId));
    }

    @Operation(summary = "已扫描表清单，供分析勾选")
    @GetMapping("/inventory")
    public HttpResult<com.cmict.dbapi.model.vo.DataSourcePreviewVO> inventory(@RequestParam String dsId) {
        return HttpResult.success(ontologyBuildService.scannedInventory(dsId));
    }

    @Operation(summary = "Schema 分析（SSE 流式）")
    @PostMapping(value = "/analyze/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter analyzeStream(@Valid @RequestBody OntologyAnalyzeDTO dto) {
        return ontologyBuildService.analyzeStream(dto);
    }

    @Operation(summary = "生成本体（SSE 步骤流式）")
    @PostMapping(value = "/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter generateStream(@Valid @RequestBody OntologyGenerateDTO dto) {
        return ontologyBuildService.generateStream(dto);
    }

    @Operation(summary = "单对象初步分析（SSE）")
    @PostMapping(value = "/reanalyze-object/analyze/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter reanalyzeObjectAnalyze(@Valid @RequestBody OntologyObjectReanalyzeDTO dto) {
        return ontologyObjectReanalyzeService.analyzeStream(dto);
    }

    @Operation(summary = "单对象重新生成（SSE）")
    @PostMapping(value = "/reanalyze-object/generate/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter reanalyzeObjectGenerate(@Valid @RequestBody OntologyObjectReanalyzeDTO dto) {
        return ontologyObjectReanalyzeService.generateStream(dto);
    }

    @Operation(summary = "上传构建补充材料")
    @PostMapping("/material/upload")
    public HttpResult<OntologyBuildMaterialVO> uploadMaterial(@RequestParam String dsId,
                                                              @RequestParam("file") MultipartFile file) {
        return HttpResult.success(ontologyMaterialService.upload(dsId, file));
    }

    @Operation(summary = "补充材料列表")
    @GetMapping("/material/list")
    public HttpResult<List<OntologyBuildMaterialVO>> listMaterials(@RequestParam String dsId) {
        return HttpResult.success(ontologyMaterialService.list(dsId));
    }

    @Operation(summary = "删除补充材料")
    @DeleteMapping("/material/{id}")
    public HttpResult<Boolean> deleteMaterial(@PathVariable String id, @RequestParam String dsId) {
        return HttpResult.success(ontologyMaterialService.delete(dsId, id));
    }
}
