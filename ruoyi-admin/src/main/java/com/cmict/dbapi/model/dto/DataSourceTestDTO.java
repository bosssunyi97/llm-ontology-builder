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
 * 数据源测试连接 数据传输类
 *
 * @author wangzh
 * @version 2023/9/1
 * @since 2023/9/1
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataSourceTestDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "连接驱动类", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "连接驱动类不能为空")
    @Size(max = 200, message = "连接驱动类长度不能超过200个字符")
    private String driverClass;

    @Schema(description = "数据库连接地址", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "数据库连接地址不能为空")
    @Size(max = 500, message = "数据库连接地址长度不能超过500个字符")
    private String jdbcUrl;

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    @Size(max = 200, message = "用户名长度不能超过200个字符")
    private String username;

    @Schema(description = "密码", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    @Size(max = 200, message = "密码长度不能超过200个字符")
    private String password;

    // 是否加密传参
    //TODO 验证这块是否有加密的逻辑
    @Schema(description = "是否加密传参：0 否；1 SM4加密Base64形式（默认）；2 SM4加密Hex形式")
    private Integer encrypt = 1;

}
