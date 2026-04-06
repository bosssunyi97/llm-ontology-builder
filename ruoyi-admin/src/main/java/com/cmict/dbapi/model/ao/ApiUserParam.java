package com.cmict.dbapi.model.ao;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 数据接口配置用户查询参数
 *
 * @author 吕胜广
 * @version 2025/3/17
 * @since 2025/3/17
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class ApiUserParam implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "姓名")
    private String nickName;

    @Schema(description = "用户名")
    private String userAccount;

    @Schema(description = "服务接口ID")
    private Long apiId;

}
