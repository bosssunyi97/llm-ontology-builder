// 数据源管理请求 统一api
import http from "@/utils/http";
import type {
  ApiResponse,
  UserListParams,
  ApiListParams,
  ApiListResponse,
  ConfigApiParams
} from "./types.js";

// 获取部门树
export const getOrgTreeApi = () => {
  return http.request<ApiResponse<any[]>>("get", "/cmict/admin/org/list");
};

export const getUserListApi = (params: UserListParams) => {
  return http.request<ApiResponse<any[]>>("get", "/cmict/admin/user/page", {
    params
  });
};

// 获取API列表
export const getApiListApi = (params: ApiListParams) => {
  return http.request<ApiResponse<ApiListResponse>>(
    "get",
    "/userapi/page",
    {
      params
    }
  );
};

// 配置用户API权限
export const configUserApiApi = (data: ConfigApiParams) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/userapi/config",
    {
      data
    }
  );
};
