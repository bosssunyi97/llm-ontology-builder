package com.cmict.dbapi.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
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
 * 指标数据绑定 实体类
 *
 * @author liuzenglu
 * @version 2025/12/16
 * @since 2025/12/16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_indicator_databinding")
@Schema(name = "IndicatorDatabinding对象", description = "指标数据绑定表")
public class IndicatorDatabinding extends Model<IndicatorDatabinding> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     **/
    public void createDefaultInfo() {
        this.id = IdUtil.getSnowflakeNextId();
        this.createdTime = new Date();
        this.updatedTime = new Date();
        this.deleted = 0;
    }

    @Schema(description = "自增主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    @TableId(value = "id", type = IdType.ASSIGN_ID)//特殊处理，存储多行数据时候要提前用这个id
    private Long id;

    @Schema(description = "所属主题主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "所属主题名称")
    private String catalogName;

    @Schema(description = "所属指标主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long metricId;

    @Schema(description = "所属指标名称")
    private String metricName;

    @Schema(description = "指标数据来源：人工录入/统计计算")
    private String dataSource;

    @Schema(description = "指标类型：单值数据，多行数据")
    private String metricType;

    @Schema(description = "录入指标值（单值/多行数据存储多条）")
    private String inputValue;

    @Schema(description = "挂接状态（未挂接 已挂接）")
    @TableField(value = "hook_status")
    private String hookStatus;


    @Schema(description = "备注字段")
    private String remark;

    @Schema(description = "服务接口编码")
    @TableField(value = "data_api_code")
    private String dataApiCode;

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