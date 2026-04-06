package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 接口数量 数据传输类
 *
 * @author wangzh
 * @version 2023/8/31
 * @since 2023/8/31
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiCountVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "接口数量")
    private Integer apiCount;

    @Schema(description = "模块ID")
    private String moduleId;

    @Schema(description = "是否已禁用：0 否，1 是")
    private Integer disabled;

}
