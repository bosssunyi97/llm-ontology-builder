package com.cmict.dbapi.model.ao;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 数据接口 查询参数
 *
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class DataApiParam implements Serializable {

    private static final long serialVersionUID = 1L;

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
    @Min(value = 0, message = "是否使用script标签：0 否，1 是")
    @Max(value = 1, message = "是否使用script标签：0 否，1 是")
    private Integer scripted;

    @Schema(description = "是否为匿名接口：0 否，1 是")
    @Min(value = 0, message = "是否为匿名接口：0 否，1 是")
    @Max(value = 1, message = "是否为匿名接口：0 否，1 是")
    private Integer anonymous;

    @Schema(description = "是否开放：0 否，1 是")
    @Min(value = 0, message = "是否开放：0 否，1 是")
    @Max(value = 1, message = "是否开放：0 否，1 是")
    private Integer openFlag;

    @Schema(description = "是否已禁用：0 否，1 是")
    @Min(value = 0, message = "是否已禁用：0 否，1 是")
    @Max(value = 1, message = "是否已禁用：0 否，1 是")
    private Integer disabled;

    @Schema(description = "服务目录ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;
}
