package com.cmict.dbapi.agent.controller;

import com.cmict.dbapi.agent.service.DatabaseMetadataTool;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.core.model.HttpResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Agent 侧数据源管理接口。
 */
@Tag(name = "Agent数据源管理")
@Validated
@RestController
@RequestMapping("/agent/datasource")
public class AgentDataSourceController {

    @Autowired
    private IDataSourceService dataSourceService;

    @Autowired
    private DatabaseMetadataTool databaseMetadataTool;

    @Operation(summary = "抽取数据源元数据并生成大模型分析素材")
    @PostMapping("/metadata/extract")
    public HttpResult<DatabaseMetadataTool.LlmMetadataPayload> extractMetadata(
            @Valid @RequestBody ExtractMetadataReq req) {
        DataSource dataSource = dataSourceService.getById(req.getDsId());
        if (dataSource == null) {
            return HttpResult.error("数据源不存在：" + req.getDsId());
        }
        return HttpResult.success(databaseMetadataTool.extractForLlm(dataSource, req.getSampleRows()));
    }

    @Data
    public static class ExtractMetadataReq {
        @NotBlank(message = "数据源ID不能为空")
        private String dsId;

        @Min(value = 1, message = "每表采样行数必须大于0")
        private Integer sampleRows = 5;

        public int getSampleRows() {
            return sampleRows == null ? 5 : sampleRows;
        }
    }
}
