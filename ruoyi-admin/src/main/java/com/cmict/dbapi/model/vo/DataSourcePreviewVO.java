package com.cmict.dbapi.model.vo;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Accessors(chain = true)
public class DataSourcePreviewVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String dsId;
    private String dbType;
    private String namespaceLabel;
    private String currentNamespace;
    private List<DataSourceNamespaceVO> namespaces = new ArrayList<>();
    private List<DataSourceTablePreviewVO> tables = new ArrayList<>();
}
