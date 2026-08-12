package com.cmict.dbapi.model.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import cn.hutool.core.date.DatePattern;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class DataSourceObjectPageVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String dsId;
    private String tableSchema;
    private String tableName;
    private String resourceName;
    private String tableComment;
    private String category;
    private Integer columnCount;
    private String label;
    private String description;

    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date scanTime;
}
