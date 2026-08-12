package com.cmict.common.progress;

import com.cmict.common.utils.uuid.IdUtils;

import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存任务进度仓库（进程内通用，后续可换 Redis 实现）
 */
public final class TaskProgressStore {

    private static final Map<String, TaskProgress> STORE = new ConcurrentHashMap<>();

    private TaskProgressStore() {
    }

    public static TaskProgress create(String title) {
        TaskProgress progress = new TaskProgress();
        progress.setTaskId(IdUtils.fastSimpleUUID());
        progress.setTitle(title);
        progress.setStatus(TaskProgressStatus.PENDING);
        progress.setMessage("任务已创建");
        STORE.put(progress.getTaskId(), progress);
        return progress;
    }

    public static TaskProgress get(String taskId) {
        return STORE.get(taskId);
    }

    public static void start(String taskId, int total, String message) {
        TaskProgress progress = require(taskId);
        progress.setStatus(TaskProgressStatus.RUNNING);
        progress.setTotal(total);
        progress.setCurrent(0);
        progress.setMessage(message);
    }

    public static void advance(String taskId, String message) {
        TaskProgress progress = require(taskId);
        progress.incrementAndGet();
        if (message != null) {
            progress.setMessage(message);
        }
    }

    public static void success(String taskId, Object result, String message) {
        TaskProgress progress = require(taskId);
        progress.setStatus(TaskProgressStatus.SUCCESS);
        progress.setResult(result);
        progress.setMessage(message);
        progress.setFinishTime(new Date());
        if (progress.getTotal() > 0) {
            progress.setCurrent(progress.getTotal());
        }
    }

    public static void fail(String taskId, String errorMessage) {
        TaskProgress progress = require(taskId);
        progress.setStatus(TaskProgressStatus.FAILED);
        progress.setErrorMessage(errorMessage);
        progress.setMessage("任务失败");
        progress.setFinishTime(new Date());
    }

    public static void remove(String taskId) {
        STORE.remove(taskId);
    }

    private static TaskProgress require(String taskId) {
        TaskProgress progress = STORE.get(taskId);
        if (progress == null) {
            throw new IllegalArgumentException("任务不存在: " + taskId);
        }
        return progress;
    }
}
