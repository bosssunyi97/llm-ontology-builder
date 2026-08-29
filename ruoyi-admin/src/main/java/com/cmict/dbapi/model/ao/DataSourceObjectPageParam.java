package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
public class DataSourceObjectPageParam implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "数据源ID不能为空")
    @Schema(description = "数据源ID")
    private String dsId;

    @Schema(description = "表名模糊查询")
    private String tableName;

    @Schema(description = "库/模式精确筛选")
    private String tableSchema;
}
