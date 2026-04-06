package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(name = "服务目录移动参数")
public class ApiCatalogMoveDTO {

    @Schema(description = "服务目录ID")
    private Long id;
    @Schema(description = "移动方向")
    private String direction;

}
