package com.cmict.ontology.graph;

import lombok.Getter;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE 步骤事件回调。
 * 注意：不能放入 LangGraph State（会序列化克隆），通过 {@link #CONTEXT} + runId 传递。
 */
@Getter
public class StepEmitter {

    /** runId -> emitter，供图节点跨线程查找 */
    public static final Map<String, StepEmitter> CONTEXT = new ConcurrentHashMap<>();

    public interface Listener {
        void onEvent(Map<String, Object> event);
    }

    private final Listener listener;

    public StepEmitter(Listener listener) {
        this.listener = listener;
    }

    public static StepEmitter require(String runId) {
        StepEmitter emitter = CONTEXT.get(runId);
        if (emitter == null) {
            throw new IllegalStateException("StepEmitter 未注册, runId=" + runId);
        }
        return emitter;
    }

    public static void bind(String runId, StepEmitter emitter) {
        CONTEXT.put(runId, emitter);
    }

    public static void unbind(String runId) {
        if (runId != null) {
            CONTEXT.remove(runId);
        }
    }

    public void stepStart(String stepId, String title) {
        emit("step_start", stepId, title, "running", null, null, null);
    }

    public void stepDelta(String stepId, String title, String thinking, String content) {
        emit("step_delta", stepId, title, "running", thinking, content, null);
    }

    public void stepEnd(String stepId, String title, String status, Object result) {
        emit("step_end", stepId, title, status, null, null, result);
    }

    public void error(String stepId, String title, String message) {
        Map<String, Object> event = baseEvent("error", stepId, title, "failed");
        event.put("message", message);
        event.put("content", message);
        listener.onEvent(event);
    }

    public void done(Map<String, Object> payload) {
        Map<String, Object> event = baseEvent("done", "persist", "完成", "success");
        if (payload != null) {
            event.put("result", payload);
            event.putAll(payload);
        }
        listener.onEvent(event);
    }

    private void emit(String type, String stepId, String title, String status,
                      String thinking, String content, Object result) {
        Map<String, Object> event = baseEvent(type, stepId, title, status);
        if (thinking != null) {
            event.put("thinking", thinking);
        }
        if (content != null) {
            event.put("content", content);
        }
        if (result != null) {
            event.put("result", result);
        }
        listener.onEvent(event);
    }

    private Map<String, Object> baseEvent(String type, String stepId, String title, String status) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("type", type);
        event.put("stepId", stepId);
        event.put("title", title);
        event.put("status", status);
        return event;
    }
}
