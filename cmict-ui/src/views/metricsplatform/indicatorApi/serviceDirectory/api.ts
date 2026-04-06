// 数据源管理请求 统一api
import http from "@/utils/http";
import type {
  ApiResponse,
  ServiceDataParams,
  DataSourceItem
} from "./types.ts";

// 获取目录树
export const getDirectoryApi = () => {
  return http.request<ApiResponse<any>>(
    "get",
    "/api-catalog/tree"
  );
};

// 新增目录
export const addDirectoryApi = (data: any) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-catalog/add",
    { data }
  );
};

// 删除目录
export const deleteDirectoryApi = (idList: Array<string>) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-catalog/delete",
    { data: idList }
  );
};

// 编辑目录
export const editDirectoryApi = (data: any) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-catalog/edit",
    { data }
  );
};

// 分页查询服务数据
export const getServiceDataApi = (params: ServiceDataParams) => {
  return http.request<ApiResponse<any>>("get", "/api-info/page", {
    params
  });
};

// 获取参数字段类型列表
export const getParamFieldTypeListApi = () => {
  return http.request<ApiResponse<any>>(
    "get",
    "/api-info/param-field-type/list"
  );
};

// 获取返回结果类型列表
export const getResultFieldTypeListApi = () => {
  return http.request<ApiResponse<any>>(
    "get",
    "/api-info/result-type/list"
  );
};

// 新增服务接口
export const addServiceApi = (data: any) => {
  return http.request<ApiResponse<any>>("post", "/api-info/add", {
    data
  });
};

// 查询服务接口详情
export const getServiceDetailApi = (params: any) => {
  return http.request<ApiResponse<any>>(
    "get",
    "/api-info/detail",
    {
      params
    }
  );
};

// 更新服务接口
export const updateServiceApi = (data: any) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-info/update",
    { data }
  );
};

// 启用服务接口
export const enableServiceApi = (idList: string[]) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-info/enable",
    { data: idList }
  );
};

// 停用服务接口
export const disableServiceApi = (idList: string[]) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-info/disable",
    { data: idList }
  );
};

// 删除服务接口
export const deleteServiceApi = (idList: string[]) => {
  return http.request<ApiResponse<any>>(
    "post",
    "/api-info/delete",
    { data: idList }
  );
};

// 获取数据源列表
export const getDataSourceListApi = () => {
  return http.request<ApiResponse<DataSourceItem[]>>(
    "get",
    "/datasource/list"
  );
};

// 预览的get请求，地址为dpiURL，请求参数为params
export const previewServiceGetApi = (url: string, params: any) => {
  return http.request<ApiResponse<any>>("get", url, { params });
};

// 预览的post请求，地址为dpiURL，请求参数为params
export const previewServicePostApi = (url: string, data: any) => {
  return http.request<ApiResponse<any>>("post", url, { data });
};

//分页查询配置某接口的用户
export const getUserListByApiIdApi = (params: any) => {
  return http.request<ApiResponse<any>>(
    "get",
    "/userapi/userpage",
    { params }
  );
};
