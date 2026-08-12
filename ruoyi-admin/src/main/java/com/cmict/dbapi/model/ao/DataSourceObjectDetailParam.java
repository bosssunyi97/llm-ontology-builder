package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serializable;

@Data
public class DataSourceObjectDetailParam implements Serializable {
    private static final long serialVersionUID = 1L;

    @NotBlank(message = "对象ID不能为空")
    @Schema(description = "数据源对象ID")
    private String id;
}
