package com.cmict.dbapi.model.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 添加数据接口 数据传输类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataApiAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "接口名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口名称不能为空")
    @Size(max = 200, message = "接口名称长度不能超过200个字符")
    private String apiName;

    @Schema(description = "接口编码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "接口编码不能为空")
    @Size(max = 200, message = "接口编码长度不能超过200个字符")
 //   @Pattern(regexp = "^[-_a-zA-Z0-9]+$", message = "接口编码格式错误")
    private String apiCode;
//
//    @Schema(description = "模块ID", requiredMode = Schema.RequiredMode.REQUIRED)
//    @NotBlank(message = "模块ID不能为空")
//    private String moduleId;

    @Schema(description = "数据源ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "数据源ID不能为空")
    private String dsId;

    @Schema(description = "执行sql", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "执行sql不能为空")
    @Size(max = 50000, message = "执行sql长度不能超过50000个字符")
    private String executedSql;

    @Schema(description = "分页查询自定义计数sql")
    @Size(max = 50000, message = "计数sql长度不能超过50000个字符")
    private String countSql;
//
    @Schema(description = "请求方式", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请求方式不能为空")
    private String requestMethod;
//
    @Schema(description = "返回结果类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "返回结果类型不能为空")
    private String resultType;
//
    @Schema(description = "是否使用script标签：0 否，1 是")
    @Min(value = 0, message = "是否使用script标签：0 否，1 是")
    @Max(value = 1, message = "是否使用script标签：0 否，1 是")
    private Integer scripted;
//
    @Schema(description = "是否为匿名接口：0 否，1 是")
    @Min(value = 0, message = "是否为匿名接口：0 否，1 是")
    @Max(value = 1, message = "是否为匿名接口：0 否，1 是")
    private Integer anonymous;
//
    @Schema(description = "是否开放：0 否，1 是")
    @Min(value = 0, message = "是否开放：0 否，1 是")
    @Max(value = 1, message = "是否开放：0 否，1 是")
    private Integer openFlag;
//
    @Schema(description = "是否已禁用：0 否，1 是")
    @Min(value = 0, message = "是否已禁用：0 否，1 是")
    @Max(value = 1, message = "是否已禁用：0 否，1 是")
    private Integer disabled;
//
    @Schema(description = "数据缓存有效时间，小于1时不使用缓存，单位：秒")
    @Min(value = 0, message = "数据缓存有效时间不能小于0")
    private Integer cacheDuration;

    @Schema(description = "备注")
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

    @Schema(description = "传入参数")
    private List<@Valid ApiParamDTO> params;

    @Schema(description = "服务目录ID", requiredMode = Schema.RequiredMode.REQUIRED)
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    @NotNull(message = "服务目录ID不能为空")
    private Long catalogId;

    @Schema(description = "数据源名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "数据源名称不能为空")
    private String dsName;

    @Schema(description = "记录数限制：0 无限制，>0 对应限制数量")
    @NotNull(message = "记录数限制不能为空")
    private Integer recordNum;

}
