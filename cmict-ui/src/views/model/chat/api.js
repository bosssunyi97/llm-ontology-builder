import request from "@/utils/request";

// 发送消息（多轮对话）
export function chatSend(data) {
  return request({
    url: "/model/chat/send",
    method: "post",
    data
  });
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
