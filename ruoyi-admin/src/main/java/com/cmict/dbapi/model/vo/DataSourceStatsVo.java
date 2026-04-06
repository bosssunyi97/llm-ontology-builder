package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * <p>
 * 数据源统计响应模型
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Data
@Schema(description = "数据源统计响应模型")
public class DataSourceStatsVo {

    @Schema(description = "数据源总数", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer total;

    @Schema(description = "按数据库类型统计", requiredMode = Schema.RequiredMode.REQUIRED)
    private Map<String, DataSourceTypeStats> types;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "数据源类型统计信息")
    public static class DataSourceTypeStats {

        @Schema(description = "该类型数据源数量", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
        private Long count;

        @Schema(description = "该类型占比", example = "33.3%", requiredMode = Schema.RequiredMode.REQUIRED)
        private String percentage;
    }
}