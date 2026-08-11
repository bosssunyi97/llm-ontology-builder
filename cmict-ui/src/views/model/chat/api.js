import request from "@/utils/request";
import { getToken } from "@/utils/auth";

// 发送消息（多轮对话）
export function chatSend(data) {
  return request({
    url: "/model/chat/send",
    method: "post",
    data
  });
}

/**
 * 流式发送消息（SSE）
 * @param {Object} data - { sessionId?, message, modelId? }
 * @param {Function} onToken  - 每收到一个 token 回调, (token: string) => void
 * @param {Function} onDone   - 流结束回调, (doneData: {sessionId: string}) => void
 * @param {Function} onError  - 出错回调, (error: Error) => void
 */
export async function chatSendStream(data, onToken, onDone, onError) {
  const baseURL = process.env.VUE_APP_BASE_API;
  const token = getToken();
  const headers = { "Content-Type": "application/json" };
  if (token) headers["Authorization"] = "Bearer " + token;

  const response = await fetch(baseURL + "/model/chat/send/stream", {
    method: "POST",
    headers,
    body: JSON.stringify(data)
  });

  if (!response.ok) {
    const text = await response.text();
    throw new Error(text || "HTTP " + response.status);
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = "";

  try {
    while (true) {
      const { done, value } = await reader.read();
      if (done) break;

      buffer += decoder.decode(value, { stream: true });
      const lines = buffer.split("\n");
      // 最后一行可能不完整，留到下次循环
      buffer = lines.pop();

      let eventName = "";
      for (const line of lines) {
        if (line.startsWith("event:")) {
          // 兼容 "event:done" 和 "event: done"
          eventName = line.substring(6).trim();
        } else if (line.startsWith("data:")) {
          // 兼容 "data:hello"（Spring 默认）和 "data: hello"
          let content = line.substring(5);
          if (content.startsWith(" ")) content = content.substring(1);
          if (eventName === "done") {
            try { onDone(JSON.parse(content)); } catch (e) { onDone({}); }
          } else {
            onToken(content);
          }
          eventName = "";
        }
      }
    }
  } catch (e) {
    reader.cancel();
    onError(e);
  }
}

// 获取当前用户的会话列表
export function chatSessions() {
  return request({
    url: "/model/chat/sessions",
    method: "get"
  });
}

// 获取会话消息历史
export function chatMessages(params) {
  return request({
    url: "/model/chat/messages",
    method: "get",
    params
  });
}

// 删除会话
export function chatDeleteSession(params) {
  return request({
    url: "/model/chat/delete",
    method: "post",
    params
  });
}
