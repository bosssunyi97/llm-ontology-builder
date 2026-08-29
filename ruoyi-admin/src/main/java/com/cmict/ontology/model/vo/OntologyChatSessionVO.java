package com.cmict.ontology.model.vo;

import com.cmict.ontology.entity.OntologyChatStep;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
public class OntologyChatSessionVO {
    private String sessionId;
    private String dsId;
    private Long modelId;
    private String status;
    private String analyzeThinking;
    private String analyzeContent;
    private String userNote;
    private String selectedTablesJson;
    private String targetMacroId;
    private List<OntologyBuildMaterialVO> materials;
    private List<OntologyChatStep> steps;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
}
