package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
public class DataSourceObjectPropertyUpdateDTO implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "属性ID不能为空")
    @Schema(description = "属性ID")
    private String id;


    @Schema(description = "描述")
    private String description;

    @Schema(description = "枚举值")
    private String enumValues;
}
