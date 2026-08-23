package com.cmict.ontology.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
@Schema(description = "本体是否存在")
public class OntologyExistsVO {

    @Schema(description = "是否存在")
    private boolean exists;

    @Schema(description = "宏观本体ID")
    private String macroId;

    @Schema(description = "本体名称")
    private String ontologyName;

    @Schema(description = "是否已发布：0未发布 1已发布")
    private Integer published;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "发布时间")
    private Date publishTime;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updateTime;
}
