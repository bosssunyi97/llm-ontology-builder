package com.cmict.ontology.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "Object-level ontology")
public class OntologyObjectVO {

    private String id;
    private String dsId;
    private String macroId;
    private String objectCode;
    private String objectName;
    private String domainId;
    private Object objectJson;
}
