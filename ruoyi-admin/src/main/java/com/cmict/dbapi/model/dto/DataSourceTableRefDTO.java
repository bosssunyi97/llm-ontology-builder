package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
public class DataSourceTableRefDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "库/模式名")
    private String tableSchema;

    @Schema(description = "表名")
    private String tableName;
}
