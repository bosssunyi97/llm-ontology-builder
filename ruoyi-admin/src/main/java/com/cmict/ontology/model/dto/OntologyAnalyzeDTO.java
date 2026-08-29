package com.cmict.ontology.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Schema 分析请求")
public class OntologyAnalyzeDTO {

    @NotBlank(message = "数据源ID不能为空")
    @Schema(description = "数据源ID")
    private String dsId;

    @NotNull(message = "模型ID不能为空")
    @Schema(description = "模型ID")
    private Long modelId;

    @Schema(description = "用户补充说明")
    private String userNote;

    @Schema(description = "参与分析的表，空则使用会话中已保存的选择")
    private java.util.List<com.cmict.dbapi.model.dto.DataSourceTableRefDTO> tables;
}
