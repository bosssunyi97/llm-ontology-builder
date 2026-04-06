package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 添加数据源 数据传输类
 *
 * @author wangzh
 * @version 2023/8/17
 * @since 2023/8/17
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataSourceAddDTO extends DataSourceTestDTO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "数据源名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "数据源名称不能为空")
    @Size(max = 200, message = "数据源名称长度不能超过200个字符")
    private String dsName;

    @Schema(description = "数据库类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "数据库类型不能为空")
    @Size(max = 100, message = "数据库类型长度不能超过100个字符")
    private String dbType;

    @Schema(description = "是否已禁用：0 否，1 是")
    @Min(value = 0, message = "是否已禁用：0 否，1 是")
    @Max(value = 1, message = "是否已禁用：0 否，1 是")
    private Integer disabled;

    @Schema(description = "备注")
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

}
