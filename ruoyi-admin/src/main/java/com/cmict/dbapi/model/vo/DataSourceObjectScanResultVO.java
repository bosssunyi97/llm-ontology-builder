package com.cmict.dbapi.model.vo;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

@Data
@Accessors(chain = true)
public class DataSourceObjectScanResultVO implements Serializable {
    private static final long serialVersionUID = 1L;

    @Schema(description = "对象数量")
    private Integer objectCount;

    @Schema(description = "属性数量")
    private Integer propertyCount;

    @Schema(description = "扫描时间")
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date scanTime;
}
