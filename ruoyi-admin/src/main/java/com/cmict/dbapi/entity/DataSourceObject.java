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

/** 数据源对象（物理表元数据） */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_data_source_object")
public class DataSourceObject extends Model<DataSourceObject> {
    private static final long serialVersionUID = 1L;

    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.category == null) {
            this.category = "数据表";
        }
        if (this.deleted == null) {
            this.deleted = 0;
        }
    }

    @Schema(description = "ID")
    private String id;
    @Schema(description = "所属数据源ID")
    private String dsId;
    @Schema(description = "库/模式名")
    private String tableSchema;
    @Schema(description = "物理表名")
    private String tableName;
    @Schema(description = "资源名称")
    private String resourceName;

    @Schema(description = "表注释(物理表COMMENT)")
    private String tableComment;
    @Schema(description = "类别")
    private String category;
    @Schema(description = "字段数")
    private Integer columnCount;
    @Schema(description = "业务名称")
    private String label;
    @Schema(description = "描述")
    private String description;
    @Schema(description = "最近扫描时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date scanTime;
    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;
    @Schema(description = "更新时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;
    @Schema(description = "是否已删除：0否1是")
    private Integer deleted;
    private String creatorId;
    private String creator;
    private String modifierId;
    private String modifier;
    private String tenantId;

    @Override
    public Serializable pkVal() { return this.id; }
}
