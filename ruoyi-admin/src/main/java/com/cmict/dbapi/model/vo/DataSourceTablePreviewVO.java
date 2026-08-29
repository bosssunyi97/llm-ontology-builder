package com.cmict.dbapi.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
public class DataSourceTablePreviewVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String tableSchema;
    private String tableName;
    private String tableComment;
    private String resourceName;
}
