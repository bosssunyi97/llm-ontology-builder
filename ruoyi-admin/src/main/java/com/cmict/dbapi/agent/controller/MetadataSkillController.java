package com.cmict.dbapi.agent.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.agent.entity.MetadataSkill;
import com.cmict.dbapi.agent.model.ao.MetadataSkillParam;
import com.cmict.dbapi.agent.model.dto.MetadataSkillUpdateDTO;
import com.cmict.dbapi.agent.service.IMetadataSkillService;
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
 * 元数据技能管理接口
 */
@Tag(name = "元数据技能管理")
@Validated
@RestController
@RequestMapping("/agent/skill")
public class MetadataSkillController extends BaseController {

    @Autowired
    private IMetadataSkillService metadataSkillService;

    @Operation(summary = "分页查询技能列表")
    @GetMapping("/page")
    public HttpResult<Page<MetadataSkill>> page(@Valid PageParam pageParam, @Valid MetadataSkillParam param) {
        return HttpResult.success(metadataSkillService.pageSkill(pageParam, param));
    }

    @Operation(summary = "查询技能详情")
    @GetMapping("/detail")
    public HttpResult<MetadataSkill> detail(@RequestParam Long id) {
        MetadataSkill skill = metadataSkillService.getById(id);
        if (skill == null) {
            return HttpResult.error("技能记录不存在");
        }
        return HttpResult.success(skill);
    }

    @Operation(summary = "更新技能")
    @PostMapping("/update")
    public HttpResult<Void> update(@Valid @RequestBody MetadataSkillUpdateDTO dto) {
        return convertBoolean(metadataSkillService.updateSkill(dto), "更新技能失败");
    }

    @Operation(summary = "删除技能")
    @PostMapping("/delete")
    public HttpResult<Void> delete(@Valid @RequestBody DeleteReq req) {
        return convertBoolean(metadataSkillService.deleteSkill(req.getIdList()), "删除技能失败");
    }

    // ----------------------------------------------------------------
    // 内部调用：根据编码查询技能
    // ----------------------------------------------------------------

    /**
     * 根据技能编码查询（供后端内部调用）
     */
    public MetadataSkill getByCode(String skillCode) {
        return metadataSkillService.getBySkillCode(skillCode);
    }

    @Data
    public static class DeleteReq {
        @NotEmpty(message = "删除ID列表不能为空")
        private List<Long> idList;
    }
}
