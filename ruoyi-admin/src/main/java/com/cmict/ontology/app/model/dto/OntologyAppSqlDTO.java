package com.cmict.ontology.app.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "执行只读SQL")
public class OntologyAppSqlDTO {

    @NotBlank(message = "数据源ID不能为空")
    @Schema(description = "数据源ID")
    private String dsId;

    @NotBlank(message = "SQL不能为空")
    @Schema(description = "查询SQL")
    private String sql;

    @Schema(description = "最大返回行数")
    private Integer maxRows;
}
