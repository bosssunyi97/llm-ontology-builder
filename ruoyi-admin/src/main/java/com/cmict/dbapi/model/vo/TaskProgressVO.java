package com.cmict.dbapi.model.vo;

import com.cmict.common.progress.TaskProgress;
import com.cmict.common.progress.TaskProgressStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class TaskProgressVO implements Serializable {
    private static final long serialVersionUID = 1L;

    private String taskId;
    private String title;
    private TaskProgressStatus status;
    private String message;
    private String errorMessage;
    private int current;
    private int total;
    private int percent;
    private Object result;
    private Date createTime;
    private Date finishTime;

    public static TaskProgressVO from(TaskProgress progress) {
        TaskProgressVO vo = new TaskProgressVO();
        vo.setTaskId(progress.getTaskId());
        vo.setTitle(progress.getTitle());
        vo.setStatus(progress.getStatus());
        vo.setMessage(progress.getMessage());
        vo.setErrorMessage(progress.getErrorMessage());
        vo.setCurrent(progress.getCurrent());
        vo.setTotal(progress.getTotal());
        vo.setPercent(progress.getPercent());
        vo.setResult(progress.getResult());
        vo.setCreateTime(progress.getCreateTime());
        vo.setFinishTime(progress.getFinishTime());
        return vo;
    }
}
