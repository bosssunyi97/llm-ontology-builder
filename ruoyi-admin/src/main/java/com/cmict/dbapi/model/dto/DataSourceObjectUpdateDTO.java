package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
public class DataSourceObjectUpdateDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "对象ID不能为空")
    @Schema(description = "数据源对象ID")
    private String id;

    @Schema(description = "业务名称")
    private String label;

    @Schema(description = "描述")
    private String description;
}
