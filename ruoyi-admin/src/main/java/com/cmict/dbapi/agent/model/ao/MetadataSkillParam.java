package com.cmict.dbapi.agent.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

/**
 * 元数据技能查询条件
 */
@Data
public class MetadataSkillParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "技能编码")
    private String skillCode;

    @Schema(description = "技能名称")
    private String skillName;

    @Schema(description = "数据源ID")
    private String dsId;
}
