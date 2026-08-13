package com.cmict.ontology.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/** Planner 输出的单个本体生成任务 */
@Data
public class OntologyTask implements Serializable {

    private static final long serialVersionUID = 1L;

    private String taskId;
    private String title;
    private String domainHint;
    private List<String> tables;
    private String description;
}
