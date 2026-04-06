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
 * 添加接口模块 数据传输类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiModuleAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "模块名称", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "模块名称不能为空")
    @Size(max = 200, message = "模块名称长度不能超过200个字符")
    private String moduleName;

    @Schema(description = "备注")
    @Size(max = 500, message = "备注长度不能超过500个字符")
    private String remark;

}
