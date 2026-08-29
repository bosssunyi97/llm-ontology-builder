package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class DataSourceObjectScanDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "数据源ID不能为空")
    @Schema(description = "数据源ID")
    private String dsId;

    @Schema(description = "要扫描的库/模式，空则仅当前连接库")
    private List<String> schemas;

    @Schema(description = "要扫描的表；空则扫描所选库/模式下全部表")
    private List<DataSourceTableRefDTO> tables;
}
