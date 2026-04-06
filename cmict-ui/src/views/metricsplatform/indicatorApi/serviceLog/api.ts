// 数据源管理请求 统一api
import http from "@/utils/http";
import type {
  ApiResponse,
  ServiceLogQueryParams,
  ServiceLogDetail
} from "./types.ts";

// 获取服务日志列表get请求
export const getServiceLogListApi = (params: ServiceLogQueryParams) => {
  return http.request<ApiResponse<any>>(
    "get",
    "/service-log/list-by-conditions",
    {
      params
    }
  );
};
// 获取服务日志详情
export const getServiceLogDetailApi = (id: string) => {
  return http.request<ApiResponse<ServiceLogDetail>>(
    "get",
    `/service-log/${id}`
  );
};

// 获取目录树
export const getDirectoryApi = () => {
  return http.request<ApiResponse<any>>(
    "get",
    "/api-catalog/tree"
  );
};
