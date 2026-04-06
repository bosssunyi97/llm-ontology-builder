package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class DataSourceConnectDto {

    @Schema(description = "数据源id")
    private String id;
}
