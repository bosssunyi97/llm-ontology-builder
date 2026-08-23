package com.cmict.ontology.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Date;

@Data
@Schema(description = "本体详情")
public class OntologyDetailVO {

    @Schema(description = "宏观本体ID")
    private String macroId;

    @Schema(description = "数据源ID")
    private String dsId;

    @Schema(description = "本体名称")
    private String ontologyName;

    @Schema(description = "本体版本")
    private String ontologyVersion;

    @Schema(description = "模型ID")
    private Long modelId;

    @Schema(description = "状态")
    private String status;

    @Schema(description = "是否已发布：0未发布 1已发布")
    private Integer published;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "发布时间")
    private Date publishTime;

    @Schema(description = "对象类数量")
    private Integer objectCount;

    @Schema(description = "关系类数量")
    private Integer relationCount;

    @Schema(description = "行动类数量")
    private Integer actionCount;

    @Schema(description = "业务域数量")
    private Integer domainCount;

    @Schema(description = "完整本体JSON")
    private String ontologyJson;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "创建时间")
    private Date createTime;

    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "更新时间")
    private Date updateTime;
}
