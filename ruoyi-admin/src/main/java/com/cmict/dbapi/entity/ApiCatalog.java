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
 * 服务目录 实体类
 *
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_api_catalog")
public class ApiCatalog extends Model<ApiCatalog> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     **/
    public void createDefaultInfo() {
        this.id = IdUtil.getSnowflakeNextId();
        if (this.deleted == null) {
            this.deleted = 0;
        }
    }

    @Schema(description = "ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "目录名称")
    private String catalogName;
    @Schema(description = "目录编码")
    private String catalogCode;
    @Schema(description = "目录级别")
    private Integer catalogRank;

    @Schema(description = "父级目录ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long parentId;

    @Schema(description = "是否已删除：0 否，1 是")
    @TableLogic
    private Integer deleted;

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

    @Schema(description = "创建人ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long creatorId;

    @Schema(description = "编辑人ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long modifierId;

    @Schema(description = "所属租户ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long tenantId;

    @Schema(description = "排序")
    private Integer sort;

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
