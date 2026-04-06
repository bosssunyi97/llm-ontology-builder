package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.List;

/**
 * 校验数据接口sql 数据传输类
 *
 * @author wangzh
 * @version 2023/9/1
 * @since 2023/9/1
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataApiCheckSqlDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "是否使用script标签：0 否，1 是")
    @Min(value = 0, message = "是否使用script标签：0 否，1 是")
    @Max(value = 1, message = "是否使用script标签：0 否，1 是")
    private Integer scripted;

    @Schema(description = "执行sql", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "执行sql不能为空")
    @Size(max = 50000, message = "执行sql长度不能超过50000个字符")
    private String executedSql;

    @Schema(description = "分页查询自定义计数sql")
    @Size(max = 50000, message = "计数sql长度不能超过50000个字符")
    private String countSql;

    @Schema(description = "传入参数")
    private List<@Valid ApiParamDTO> params;

}
