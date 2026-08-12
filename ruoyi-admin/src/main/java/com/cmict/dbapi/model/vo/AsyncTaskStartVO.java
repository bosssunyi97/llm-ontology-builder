package com.cmict.dbapi.model.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AsyncTaskStartVO implements Serializable {
    private static final long serialVersionUID = 1L;
    private String taskId;
}
