package com.cmict.dbapi.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 新建服务目录 数据传输类
 *
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiCatalogAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "父级目录ID（如果创建一级目录则传null）")
    private Long parentId;
    @Schema(description = "目录编码")
    private String catalogCode;
    @Schema(description = "目录名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "目录名称不能为空")
    @Size(max = 200, message = "目录名称长度不能超过200个字符")
    private String catalogName;

    @Schema(description = "备注")
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

}
