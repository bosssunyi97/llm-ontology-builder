package com.cmict.common.progress;

import java.io.Serializable;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 通用任务进度模型（已处理数/总数）
 */
public class TaskProgress implements Serializable {
    private static final long serialVersionUID = 1L;

    private String taskId;
    private String title;
    private volatile TaskProgressStatus status = TaskProgressStatus.PENDING;
    private volatile String message;
    private volatile String errorMessage;
    private final AtomicInteger current = new AtomicInteger(0);
    private volatile int total;
    private volatile Object result;
    private final Date createTime = new Date();
    private volatile Date finishTime;

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public TaskProgressStatus getStatus() { return status; }
    public void setStatus(TaskProgressStatus status) { this.status = status; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public int getCurrent() { return current.get(); }
    public void setCurrent(int value) { this.current.set(value); }
    public int incrementAndGet() { return this.current.incrementAndGet(); }
    public int getTotal() { return total; }
    public void setTotal(int total) { this.total = Math.max(total, 0); }
    public Object getResult() { return result; }
    public void setResult(Object result) { this.result = result; }
    public Date getCreateTime() { return createTime; }
    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }

    /** 百分比 0-100 */
    public int getPercent() {
        if (total <= 0) {
            return status == TaskProgressStatus.SUCCESS ? 100 : 0;
        }
        int p = (int) Math.round(getCurrent() * 100.0 / total);
        return Math.max(0, Math.min(100, p));
    }
}
