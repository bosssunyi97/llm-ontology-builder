package com.cmict.ontology.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.spring.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/** 宏观本体（数据源级） */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_ontology_macro")
public class OntologyMacro extends Model<OntologyMacro> {

    private static final long serialVersionUID = 1L;

    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.deleted == null) {
            this.deleted = 0;
        }
        if (this.status == null) {
            this.status = "CONFIRMED";
        }
        if (this.published == null) {
            this.published = 0;
        }
        if (this.versionSeq == null) {
            this.versionSeq = 1;
        }
        if (this.isDefault == null) {
            this.isDefault = 1;
        }
    }

    @Schema(description = "ID")
    private String id;
    @Schema(description = "数据源ID")
    private String dsId;
    @Schema(description = "本体名称")
    private String ontologyName;
    @Schema(description = "本体版本")
    private String ontologyVersion;
    @Schema(description = "版本序号，预留多版本")
    private Integer versionSeq;
    @Schema(description = "是否默认版本：1是 0否，预留多版本")
    private Integer isDefault;
    @Schema(description = "宏观本体JSON")
    private String ontologyJson;
    @Schema(description = "生成所用模型ID")
    private Long modelId;
    @Schema(description = "状态：DRAFT/CONFIRMED")
    private String status;
    @Schema(description = "对象类数量")
    private Integer objectCount;
    @Schema(description = "关系类数量")
    private Integer relationCount;
    @Schema(description = "行动类数量")
    private Integer actionCount;
    @Schema(description = "业务域数量")
    private Integer domainCount;
    @Schema(description = "备注")
    private String remark;
    @Schema(description = "是否已发布：0未发布 1已发布")
    private Integer published;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    @Schema(description = "发布时间")
    private Date publishTime;
    @Schema(description = "连接器凭证")
    private String connectorToken;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;
    @TableLogic
    private Integer deleted;
    private String creator;
    private String modifier;

    @Override
    public Serializable pkVal() {
        return this.id;
    }
}
