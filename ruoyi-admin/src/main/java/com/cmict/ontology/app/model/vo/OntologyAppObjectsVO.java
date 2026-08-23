package com.cmict.ontology.app.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "批量对象明细")
public class OntologyAppObjectsVO {

    private String dsId;
    private String ontologyName;
    private Boolean published;
    private List<OntologyAppObjectItemVO> objects;
}
