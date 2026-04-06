package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 数据源详情 数据传输类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataSourceDetails extends DataSourcePageVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "数据库连接地址")
    private String jdbcUrl;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "密码")
    private String password;

}
