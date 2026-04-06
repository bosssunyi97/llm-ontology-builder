package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 接口传入参数 数据传输类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiParamDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "参数字段", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "参数字段不能为空")
    @Size(max = 100, message = "参数字段长度不能超过100个字符")
//    @Pattern(regexp = "^[a-z][a-zA-Z]+$", message = "参数字段格式错误")
    private String paramField;

    @Schema(description = "参数名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "参数名称不能为空")
    @Size(max = 200, message = "参数名称长度不能超过200个字符")
    private String paramName;

    @Schema(description = "字段类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "字段类型不能为空")
    private String fieldType;

    @Schema(description = "是否必填：0 否，1 是")
    @Min(value = 0, message = "是否必填：0 否，1 是")
    @Max(value = 1, message = "是否必填：0 否，1 是")
    private Integer required;
//
    @Schema(description = "最小值")
    @Size(max = 50, message = "最小值长度不能超过50个字符")
    private String minSize;
//
    @Schema(description = "最大值")
    @Size(max = 50, message = "最大值长度不能超过50个字符")
    private String maxSize;
//
    @Schema(description = "字段校验正则表达式")
    @Size(max = 1000, message = "正则表达式长度不能超过1000个字符")
    private String regularExpression;

    @Schema(description = "备注")
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

}
