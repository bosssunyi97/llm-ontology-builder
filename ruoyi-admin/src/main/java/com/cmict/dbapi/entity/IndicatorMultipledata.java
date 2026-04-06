package com.cmict.dbapi.entity;

import cn.hutool.core.date.DatePattern;
import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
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

/**
 * 人工录入多行指标数据 实体类
 *
 * @author liuzenglu
 * @version 2025/12/17
 * @since 2025/12/17
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_indicator_multipledata")
@Schema(name = "IndicatorMultipledata对象", description = "人工录入多行指标数据表")
public class IndicatorMultipledata extends Model<IndicatorMultipledata> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     **/
    public void createDefaultInfo() {
        this.createdTime = new Date();
        this.updatedTime = new Date();
        this.deleted = 0;
    }

    @Schema(description = "自增主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "所属指标绑定主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long indicatorDatabindingId;

    @Schema(description = "录入指标值（单值/多行数据存储多条）")
    private String inputValue;

    @Schema(description = "数据维度")
    private String indicatorWd;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    @TableField(value = "created_time")
    private Date createdTime;

    @Schema(description = "更新时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    @TableField(value = "updated_time")
    private Date updatedTime;

    @Schema(description = "创建人ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long creatorId;

    @Schema(description = "创建人名称")
    private String creator;

    @Schema(description = "修改人ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long modifierId;

    @Schema(description = "修改人名称")
    private String modifier;

    @Schema(description = "租户ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long tenantId;

    @Schema(description = "是否删除（0-未删除 1-已删除）")
    @TableLogic
    private Integer deleted;

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}