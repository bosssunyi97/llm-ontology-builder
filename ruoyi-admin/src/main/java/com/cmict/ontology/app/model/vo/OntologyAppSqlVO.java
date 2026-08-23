package com.cmict.ontology.app.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "只读SQL结果")
public class OntologyAppSqlVO {

    private List<String> columns;
    private List<List<Object>> rows;
    private Integer rowCount;
    private Boolean truncated;
}
