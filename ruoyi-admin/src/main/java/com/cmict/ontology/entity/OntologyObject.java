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

/** 微观本体（对象类级） */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_ontology_object")
public class OntologyObject extends Model<OntologyObject> {

    private static final long serialVersionUID = 1L;

    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.deleted == null) {
            this.deleted = 0;
        }
    }

    @Schema(description = "ID")
    private String id;
    @Schema(description = "宏观本体ID")
    private String macroId;
    @Schema(description = "数据源ID")
    private String dsId;
    @Schema(description = "对象类编码")
    private String objectCode;
    @Schema(description = "对象类名称")
    private String objectName;
    @Schema(description = "业务域ID")
    private String domainId;
    @Schema(description = "对象类JSON")
    private String objectJson;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;
    @TableLogic
    private Integer deleted;

    @Override
    public Serializable pkVal() {
        return this.id;
    }
}
