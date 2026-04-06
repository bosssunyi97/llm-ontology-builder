package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * <p>
 * 主题目录统计响应模型
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Data
@Schema(description = "主题目录统计响应模型")
public class ThemeCatalogStatsVo {

    @Schema(description = "主题目录总数", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer total;

    @Schema(description = "按状态统计")
    private Map<String, Long> status;
}