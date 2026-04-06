import request from "@/utils/request";

// 获取部门树
export function getOrgTreeApi() {
  return request({ url: "/admin/org/list", method: "get" });
}

// 获取用户列表
export function getUserListApi(params) {
  return request({ url: "/admin/user/page", method: "get", params });
}

// 获取API列表（含配置状态）
export function getApiListApi(params) {
  return request({ url: "/userapi/page", method: "get", params });
}

// 配置用户API权限
export function configUserApiApi(data) {
  return request({ url: "/userapi/config", method: "post", data });
}
