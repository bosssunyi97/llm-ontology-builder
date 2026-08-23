package com.cmict.ontology.app.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "对象明细项")
public class OntologyAppObjectItemVO {

    @Schema(description = "对象编码")
    private String objectCode;
    @Schema(description = "对象名称")
    private String objectName;
    @Schema(description = "业务域")
    private String domainId;
    @Schema(description = "对象级本体JSON")
    private Object objectJson;
}
