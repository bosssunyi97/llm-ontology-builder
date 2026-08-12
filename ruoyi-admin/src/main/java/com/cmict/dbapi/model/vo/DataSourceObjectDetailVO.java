package com.cmict.dbapi.model.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class DataSourceObjectDetailVO extends DataSourceObjectPageVO {
    private List<DataSourceObjectPropertyVO> properties;
}
