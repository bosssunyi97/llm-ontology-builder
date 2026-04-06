package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 数据源信息 数据展示类
 *
 * @author wangzh
 * @version 2023/8/17
 * @since 2023/8/17
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataSourceInfo extends DataSourceBaseVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "连接驱动类")
    private String driverClass;

    @Schema(description = "数据库连接地址")
    private String jdbcUrl;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "密码")
    private String password;

}
