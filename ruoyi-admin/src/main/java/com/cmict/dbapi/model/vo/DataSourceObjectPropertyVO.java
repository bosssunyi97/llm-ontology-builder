package com.cmict.dbapi.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;

@Data
public class DataSourceObjectPropertyVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String id;
    private String objectId;
    private String columnName;
    private String dataType;
    private String columnComment;
    private String description;
    private String enumValues;
    private Integer isPk;
    private Integer isNullable;
    private Integer ordinalPosition;
}
