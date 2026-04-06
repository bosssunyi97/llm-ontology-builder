package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 查询某接口分配给了哪些用户分页查询信息 数据展示类
 *
 * @author 吕胜广
 * @version 2025/3/17
 * @since 2025/3/17
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiUserPageVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "用户ID")
    private String userId;

    @Schema(description = "姓名")
    private String nickName;

    @Schema(description = "账号")
    private String userAccount;

    @Schema(description = "部门")
    private String orgNames;

    @Schema(description = "角色")
    private String roleNames;

    @Schema(description = "职务")
    private String postNames;

    @Schema(description = "电话")
    private String phone;


}
