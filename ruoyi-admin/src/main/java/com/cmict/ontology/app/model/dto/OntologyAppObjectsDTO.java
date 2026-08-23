package com.cmict.ontology.app.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "批量获取对象明细")
public class OntologyAppObjectsDTO {

    @NotBlank(message = "数据源ID不能为空")
    @Schema(description = "数据源ID")
    private String dsId;

    @NotEmpty(message = "对象编码不能为空")
    @Schema(description = "对象编码列表")
    private List<String> objectCodes;
}
