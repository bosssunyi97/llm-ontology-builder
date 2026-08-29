package com.cmict.ontology.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.spring.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("t_ontology_chat_session")
public class OntologyChatSession extends Model<OntologyChatSession> {
    private static final long serialVersionUID = 1L;

    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.deleted == null) this.deleted = 0;
        if (this.status == null) this.status = "DRAFT";
    }

    private String id;
    private String dsId;
    private Long modelId;
    @Schema(description = "DRAFT/ANALYZED/GENERATING/GENERATED")
    private String status;
    private String analyzeThinking;
    private String analyzeContent;
    private String userNote;
    private String supplementBrief;
    private String materialDigest;
    @Schema(description = "本次构建勾选的表 JSON")
    private String selectedTablesJson;
    @Schema(description = "目标宏观本体ID，预留多版本")
    private String targetMacroId;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @TableLogic
    private Integer deleted;
    private String creator;
    private String modifier;

    @Override
    public Serializable pkVal() { return id; }
}
