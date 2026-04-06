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
 * 接口传入参数 实体类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_api_param")
public class ApiParam extends Model<ApiParam> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     *
     * @param apiId
     */
    public void createDefaultInfo(Long apiId) {
        this.id = IdUtil.getSnowflakeNextId();
        this.apiId = apiId;
        if (this.required == null) {
            this.required = 0;
        }
        if (this.deleted == null) {
            this.deleted = 0;
        }
    }

    @Schema(description = "ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "接口ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long apiId;

    @Schema(description = "参数字段")
    private String paramField;

    @Schema(description = "参数名称")
    private String paramName;

    @Schema(description = "字段类型")
    private String fieldType;

    @Schema(description = "是否必填：0 否，1 是")
    private Integer required;

    @Schema(description = "最小值")
    private String minSize;

    @Schema(description = "最大值")
    private String maxSize;

    @Schema(description = "字段校验正则表达式")
    private String regularExpression;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;

    @Schema(description = "是否已删除：0 否，1 是")
    @TableLogic
    private Integer deleted;

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
