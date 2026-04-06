package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 服务目录主键集合 数据传输类
 *
 * @author 吕胜广
 * @version 2025/3/4
 * @since 2025/3/4
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class ApiCatalogIdListDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotEmpty(message = "ID不能为空")
    private List<@NotNull(message = "ID不能为空") Long> idList;

}
