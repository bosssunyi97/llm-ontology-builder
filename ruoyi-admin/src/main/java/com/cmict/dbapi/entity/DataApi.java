package com.cmict.dbapi.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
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
 * 数据接口 实体类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_data_api")
public class DataApi extends Model<DataApi> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     **/
    public void createDefaultInfo() {
        this.id = IdUtil.getSnowflakeNextId();
        if (this.scripted == null) {
            this.scripted = 0;
        }
        if (this.anonymous == null) {
            this.anonymous = 1;
        }
        if (this.openFlag == null) {
            this.openFlag = 0;
        }
        if (this.disabled == null) {
            this.disabled = 0;
        }
        if (this.cacheDuration == null) {
            this.cacheDuration = 0;
        }
        if (this.deleted == null) {
            this.deleted = 0;
        }
        if (this.releaseFlag == null) {
            this.releaseFlag = 0;
        }
    }

    @Schema(description = "ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "接口名称")
    private String apiName;

    @Schema(description = "接口编码")
    private String apiCode;

    @Schema(description = "模块ID")
    private String moduleId;

    @Schema(description = "数据源ID")
    private String dsId;

    @Schema(description = "执行sql")
    private String executedSql;

    @Schema(description = "分页查询自定义计数sql")
    private String countSql;

    @Schema(description = "请求方式")
    private String requestMethod;

    @Schema(description = "返回结果类型")
    private String resultType;

    @Schema(description = "是否使用script标签：0 否，1 是")
    private Integer scripted;

    @Schema(description = "是否为匿名接口：0 否，1 是")
    private Integer anonymous;

    @Schema(description = "是否开放：0 否，1 是")
    private Integer openFlag;

    @Schema(description = "是否已禁用：0 否，1 是")
    private Integer disabled;

    @Schema(description = "数据缓存有效时间，小于1时不使用缓存，单位：秒")
    private Integer cacheDuration;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;

    @Schema(description = "更新时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;

    @Schema(description = "是否已删除：0 否，1 是")
    @TableLogic
    private Integer deleted;

    @Schema(description = "创建人ID")
    private String creatorId;

    @Schema(description = "创建人姓名")
    private String creator;

    @Schema(description = "编辑人ID")
    private String modifierId;

    @Schema(description = "编辑人姓名")
    private String modifier;

    @Schema(description = "所属租户ID")
    private String tenantId;

    @Schema(description = "服务目录ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "记录数限制：0 无限制，>0 对应限制数量")
    private Integer recordNum;

    @Schema(description = "发布状态：0 未发布，1 已发布")
    private Integer releaseFlag;

    @Schema(description = "数据源名称")
    private String dsName;

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
