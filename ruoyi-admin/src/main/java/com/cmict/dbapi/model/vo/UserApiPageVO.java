package com.cmict.dbapi.model.vo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 数据接口配置分页查询信息 数据展示类
 *
 * @author 吕胜广
 * @version 2025/3/13
 * @since 2025/3/13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class UserApiPageVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "配置状态：0 未配置，1 已配置")
    private Integer configFlag;

    @Schema(description = "接口ID")
    private String apiId;

    @Schema(description = "接口名称")
    private String apiName;

    @Schema(description = "数据源名称")
    private String dsName;

    @Schema(description = "接口创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date apiCreateTime;

    @Schema(description = "发布状态：0 未发布，1 已发布")
    private Integer releaseFlag;


}
