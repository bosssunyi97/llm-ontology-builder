package com.cmict.dbapi.model.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 数据接口基础信息 数据展示类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataApiBaseVO implements Serializable {

    private static final long serialVersionUID = 1L;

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

    @Schema(description = "记录数限制：0 无限制，>0 对应限制数量")
    private Integer recordNum;
}
