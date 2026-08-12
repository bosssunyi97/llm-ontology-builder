package com.cmict.dbapi.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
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

/** 数据源对象属性（物理字段元数据） */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_data_source_object_property")
public class DataSourceObjectProperty extends Model<DataSourceObjectProperty> {
    private static final long serialVersionUID = 1L;

    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.deleted == null) this.deleted = 0;
        if (this.isPk == null) this.isPk = 0;
        if (this.isNullable == null) this.isNullable = 1;
    }

    @Schema(description = "ID")
    private String id;
    @Schema(description = "所属数据源对象ID")
    private String objectId;
    @Schema(description = "所属数据源ID")
    private String dsId;
    @Schema(description = "物理字段名")
    private String columnName;
    @Schema(description = "字段类型")
    private String dataType;
    @Schema(description = "库表字段注释")
    private String columnComment;
    @Schema(description = "描述")
    private String description;
    @Schema(description = "枚举值")
    private String enumValues;
    @Schema(description = "是否主键：0否1是")
    private Integer isPk;
    @Schema(description = "是否可空：0否1是")
    private Integer isNullable;
    @Schema(description = "字段序号")
    private Integer ordinalPosition;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;
    private Integer deleted;
    private String creatorId;
    private String creator;
    private String modifierId;
    private String modifier;
    private String tenantId;

    @Override
    public Serializable pkVal() { return this.id; }
}
