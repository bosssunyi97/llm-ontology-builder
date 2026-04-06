import request from "@/utils/request";

// 获取服务日志列表
export function getServiceLogListApi(params) {
  return request({ url: "/service-log/list-by-conditions", method: "get", params });
}

// 获取服务日志详情
export function getServiceLogDetailApi(id) {
  return request({ url: "/service-log/" + id, method: "get" });
}

// 获取目录树
export function getDirectoryApi() {
  return request({ url: "/api-catalog/tree", method: "get" });
}
