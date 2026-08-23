package com.cmict.ontology.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
@Schema(description = "已发布本体")
public class OntologyPublishedVO {

    @Schema(description = "宏观本体ID")
    private String macroId;

    @Schema(description = "数据源ID")
    private String dsId;

    @Schema(description = "数据源名称")
    private String dsName;

    @Schema(description = "数据库类型")
    private String dbType;

    @Schema(description = "本体名称")
    private String ontologyName;

    @Schema(description = "本体版本")
    private String ontologyVersion;

    @Schema(description = "对象类数量")
    private Integer objectCount;

    @Schema(description = "关系类数量")
    private Integer relationCount;

    @Schema(description = "行动类数量")
    private Integer actionCount;

    @Schema(description = "业务域数量")
    private Integer domainCount;

    @Schema(description = "是否已发布：0未发布 1已发布")
    private Integer published;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "发布时间")
    private Date publishTime;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updateTime;
}
