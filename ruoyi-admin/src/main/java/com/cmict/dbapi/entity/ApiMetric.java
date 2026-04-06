package com.cmict.dbapi.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.activerecord.Model;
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
 * 数据查询指标实体类
 *
 * @author system
 * @since 2025-12-16
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_api_metric")
@Schema(name = "ApiMetric对象", description = "数据查询指标")
public class ApiMetric extends Model<ApiMetric> {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @Schema(description = "所属主题ID")
    private Long catalogId;

    @Schema(description = "指标名称")
    private String metricName;

    @Schema(description = "指标编码")
    private String metricCode;

    @Schema(description = "指标定义（描述）")
    private String metricDefinition;

    @Schema(description = "指标单位")
    private String metricUnit;

    @Schema(description = "指标数据来源：STATISTIC_CALCULATION-统计计算，MANUAL_INPUT-人工录入")
    private String dataSource;

    @Schema(description = "指标类型：SINGLE_LEVEL-单级指标，MULTI_LEVEL-多行指标")
    private String metricType;

    @TableLogic
    @Schema(description = "是否已删除：0 否，1 是")
    private Integer deleted;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;

    @Schema(description = "修改时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;

    @Schema(description = "创建人ID")
    private Long creatorId;

    @Schema(description = "修改人ID")
    private Long modifierId;

    @Schema(description = "租户ID")
    private Long tenantId;

    @Schema(description = "创建人名称")
    private String creator;

    @Schema(description = "修改人名称")
    private String modifier;

    @Override
    public Serializable pkVal() {
        return this.id;
    }
}