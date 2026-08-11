package com.cmict.model.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.frame.mybatisplus.model.PageParam;
import com.cmict.model.entity.ModelConfig;
import com.cmict.model.model.ao.ModelConfigQueryParam;
import com.cmict.model.model.dto.ModelConfigSaveDTO;
import com.cmict.model.service.IModelConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 模型配置管理接口
 */
@Tag(name = "模型配置管理")
@Validated
@RestController
@RequestMapping("/model/config")
@RequiredArgsConstructor
public class ModelConfigController extends BaseController {

    private final IModelConfigService modelConfigService;

    @Operation(summary = "分页查询模型列表")
    @GetMapping("/page")
    public HttpResult<Page<ModelConfig>> page(@Valid PageParam pageParam,
                                              @Valid ModelConfigQueryParam param) {
        return HttpResult.success(modelConfigService.pageList(pageParam, param));
    }

    @Operation(summary = "查询所有启用的模型（下拉选用）")
    @GetMapping("/list")
    public HttpResult<List<ModelConfig>> list(@RequestParam(required = false) String modelType) {
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ModelConfig> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(modelType != null, ModelConfig::getModelType, modelType)
                .eq(ModelConfig::getStatus, 1)
                .orderByAsc(ModelConfig::getModelType)
                .orderByDesc(ModelConfig::getIsDefault)
                .orderByDesc(ModelConfig::getCreateTime);
        return HttpResult.success(modelConfigService.list(wrapper));
    }

    @Operation(summary = "查询模型详情")
    @GetMapping("/detail")
    public HttpResult<ModelConfig> detail(@RequestParam @NotNull Long id) {
        return HttpResult.success(modelConfigService.getByIdRequired(id));
    }

    @Operation(summary = "新增模型")
    @PostMapping("/add")
    public HttpResult<Void> add(@Valid @RequestBody ModelConfigSaveDTO dto) {
        return convertBoolean(modelConfigService.addModel(dto), "新增模型失败");
    }

    @Operation(summary = "更新模型")
    @PostMapping("/update")
    public HttpResult<Void> update(@Valid @RequestBody ModelConfigSaveDTO dto) {
        return convertBoolean(modelConfigService.updateModel(dto), "更新模型失败");
    }

    @Operation(summary = "删除模型")
    @PostMapping("/delete")
    public HttpResult<Void> delete(@RequestParam @NotNull Long id) {
        return convertBoolean(modelConfigService.deleteModel(id), "删除模型失败");
    }
}
