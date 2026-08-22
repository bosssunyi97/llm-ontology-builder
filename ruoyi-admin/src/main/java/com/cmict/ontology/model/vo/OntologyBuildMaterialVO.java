package com.cmict.ontology.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.util.Date;

@Data
public class OntologyBuildMaterialVO {
    private String id;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private Integer textChars;
    private String preview;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
}
