package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 接口模块 查询参数
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class ApiModuleParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "模块名称")
    private String moduleName;

}
