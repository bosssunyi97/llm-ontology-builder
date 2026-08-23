package com.cmict.ontology.controller;

import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.ontology.model.dto.OntologyDeleteDTO;
import com.cmict.ontology.model.dto.OntologyObjectUpdateDTO;
import com.cmict.ontology.model.dto.OntologyPublishDTO;
import com.cmict.ontology.model.vo.OntologyDetailVO;
import com.cmict.ontology.model.vo.OntologyExistsVO;
import com.cmict.ontology.model.vo.OntologyObjectVO;
import com.cmict.ontology.model.vo.OntologyPublishedVO;
import com.cmict.ontology.service.IOntologyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "本体管理")
@RestController
@RequestMapping("/ontology")
@RequiredArgsConstructor
public class OntologyController extends BaseController {

    private final IOntologyService ontologyService;

    @Operation(summary = "检查本体是否存在")
    @GetMapping("/exists")
    public HttpResult<OntologyExistsVO> exists(@RequestParam String dsId) {
        return HttpResult.success(ontologyService.exists(dsId));
    }

    @Operation(summary = "获取本体详情")
    @GetMapping("/detail")
    public HttpResult<OntologyDetailVO> detail(@RequestParam String dsId) {
        return HttpResult.success(ontologyService.getDetail(dsId));
    }

    @Operation(summary = "获取宏观本体 JSON")
    @GetMapping("/macro")
    public HttpResult<Object> macro(@RequestParam String dsId) {
        return HttpResult.success(ontologyService.getMacroJson(dsId));
    }

    @Operation(summary = "获取对象级本体")
    @GetMapping("/object")
    public HttpResult<OntologyObjectVO> object(@RequestParam String dsId, @RequestParam String objectCode) {
        return HttpResult.success(ontologyService.getObject(dsId, objectCode));
    }

    @Operation(summary = "更新对象级本体")
    @PutMapping("/object")
    public HttpResult<Boolean> updateObject(@Valid @RequestBody OntologyObjectUpdateDTO dto) {
        return HttpResult.success(ontologyService.updateObject(dto));
    }

    @Operation(summary = "删除本体")
    @DeleteMapping("/delete")
    public HttpResult<Boolean> delete(@Valid @RequestBody OntologyDeleteDTO dto) {
        return HttpResult.success(ontologyService.deleteByDsId(dto));
    }

    @Operation(summary = "发布本体")
    @PostMapping("/publish")
    public HttpResult<Boolean> publish(@Valid @RequestBody OntologyPublishDTO dto) {
        return HttpResult.success(ontologyService.publish(dto));
    }

    @Operation(summary = "取消发布本体")
    @PostMapping("/unpublish")
    public HttpResult<Boolean> unpublish(@Valid @RequestBody OntologyPublishDTO dto) {
        return HttpResult.success(ontologyService.unpublish(dto));
    }

    @Operation(summary = "已发布本体列表")
    @GetMapping("/published")
    public HttpResult<List<OntologyPublishedVO>> published() {
        return HttpResult.success(ontologyService.listPublished());
    }
}
