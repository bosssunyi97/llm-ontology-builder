package com.cmict.dbapi.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
public class DataSourceNamespaceVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private boolean current;
    private int tableCount;
}
