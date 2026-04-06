package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 数据源 查询参数
 *
 * @author wangzh
 * @version 2023/8/17
 * @since 2023/8/17
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class DataSourceParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "数据源名称")
    private String dsName;

    @Schema(description = "数据库类型")
    private String dbType;

    @Schema(description = "是否已禁用，为空时查询全部：0 否，1 是")
    @Min(value = 0, message = "是否已禁用：0 否，1 是")
    @Max(value = 1, message = "是否已禁用：0 否，1 是")
    private Integer disabled;

}
