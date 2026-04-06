package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 枚举项视图对象
 *
 * @author system
 * @since 2025-12-16
 */
@Data
@Schema(name = "EnumItemVO", description = "枚举项视图对象")
public class EnumItemVO {

    @Schema(description = "枚举编码")
    private String code;

    @Schema(description = "枚举名称")
    private String name;
}