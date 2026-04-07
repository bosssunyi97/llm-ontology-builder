package com.cmict.dbapi.agent.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.agent.entity.SysPrompt;
import com.cmict.dbapi.agent.model.ao.SysPromptParam;
import com.cmict.dbapi.agent.model.dto.SysPromptAddDTO;
import com.cmict.dbapi.agent.model.dto.SysPromptUpdateDTO;
import com.cmict.dbapi.agent.service.ISysPromptService;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.frame.mybatisplus.model.PageParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Agent 提示词管理接口
 */
@Tag(name = "Agent提示词管理")
@Validated
@RestController
@RequestMapping("/agent/prompt")
public class SysPromptController extends BaseController {

    @Autowired
    private ISysPromptService sysPromptService;

    @Operation(summary = "分页查询提示词")
    @GetMapping("/page")
    public HttpResult<Page<SysPrompt>> page(@Valid PageParam pageParam, @Valid SysPromptParam param) {
        return HttpResult.success(sysPromptService.pagePrompt(pageParam, param));
    }

    @Operation(summary = "查询提示词详情")
    @GetMapping("/detail")
    public HttpResult<SysPrompt> detail(@RequestParam Long id) {
        SysPrompt prompt = sysPromptService.getById(id);
        if (prompt == null) {
            return HttpResult.error("提示词不存在");
        }
        return HttpResult.success(prompt);
    }

    @Operation(summary = "新增提示词")
    @PostMapping("/add")
    public HttpResult<Void> add(@Valid @RequestBody SysPromptAddDTO dto) {
        return convertBoolean(sysPromptService.addPrompt(dto), "新增提示词失败");
    }

    @Operation(summary = "更新提示词")
    @PostMapping("/update")
    public HttpResult<Void> update(@Valid @RequestBody SysPromptUpdateDTO dto) {
        return convertBoolean(sysPromptService.updatePrompt(dto), "更新提示词失败");
    }

    @Operation(summary = "删除提示词")
    @PostMapping("/delete")
    public HttpResult<Void> delete(@Valid @RequestBody DeleteReq req) {
        return convertBoolean(sysPromptService.deletePrompt(req.getIdList()), "删除提示词失败");
    }

    // ----------------------------------------------------------------
    // 内部调用：根据编码查询提示词
    // ----------------------------------------------------------------

    /**
     * 根据提示词编码查询（供后端内部调用）
     * <p>示例：sysPromptController.getByCode("rag_system_prompt")</p>
     */
    public SysPrompt getByCode(String promptCode) {
        return sysPromptService.getByPromptCode(promptCode);
    }

    @Data
    public static class DeleteReq {
        @NotEmpty(message = "删除ID列表不能为空")
        private List<Long> idList;
    }
}
