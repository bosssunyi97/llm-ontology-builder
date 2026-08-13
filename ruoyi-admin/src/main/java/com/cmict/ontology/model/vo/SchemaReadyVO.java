package com.cmict.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Schema 就绪状态")
public class SchemaReadyVO {

    @Schema(description = "是否就绪")
    private boolean ready;

    @Schema(description = "表数量")
    private int tableCount;

    @Schema(description = "提示信息")
    private String message;
}
