package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 用户配置数据接口 查询参数
 *
 * @author 吕胜广
 * @version 2025/3/13
 * @since 2025/3/13
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class UserApiParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "接口名称")
    private String apiName;

    @Schema(description = "服务ID")
    private Long apiId;

    @Schema(description = "配置状态：0 未配置，1 已配置")
    private Integer configFlag;
}
