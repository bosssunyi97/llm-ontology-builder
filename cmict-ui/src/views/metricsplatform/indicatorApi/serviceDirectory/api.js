import request from "@/utils/request";

// 获取目录树
export function getDirectoryApi() {
  return request({ url: "/api-catalog/tree", method: "get" });
}

// 新增目录
export function addDirectoryApi(data) {
  return request({ url: "/api-catalog/add", method: "post", data });
}

// 删除目录
export function deleteDirectoryApi(idList) {
  return request({ url: "/api-catalog/delete", method: "post", data: idList });
}

// 编辑目录
export function editDirectoryApi(data) {
  return request({ url: "/api-catalog/edit", method: "post", data });
}

// 分页查询服务数据
export function getServiceDataApi(params) {
  return request({ url: "/api-info/page", method: "get", params });
}

// 获取参数字段类型列表
export function getParamFieldTypeListApi() {
  return request({ url: "/api-info/param-field-type/list", method: "get" });
}

// 获取返回结果类型列表
export function getResultFieldTypeListApi() {
  return request({ url: "/api-info/result-type/list", method: "get" });
}

// 新增服务接口
export function addServiceApi(data) {
  return request({ url: "/api-info/add", method: "post", data });
}

// 查询服务接口详情
export function getServiceDetailApi(params) {
  return request({ url: "/api-info/detail", method: "get", params });
}

// 更新服务接口
export function updateServiceApi(data) {
  return request({ url: "/api-info/update", method: "post", data });
}

// 启用服务接口
export function enableServiceApi(idList) {
  return request({ url: "/api-info/enable", method: "post", data: idList });
}

// 停用服务接口
export function disableServiceApi(idList) {
  return request({ url: "/api-info/disable", method: "post", data: idList });
}

// 删除服务接口
export function deleteServiceApi(idList) {
  return request({ url: "/api-info/delete", method: "post", data: idList });
}

// 获取数据源列表
export function getDataSourceListApi() {
  return request({ url: "/datasource/list", method: "get" });
}

// 预览 GET 请求
export function previewServiceGetApi(url, params) {
  return request({ url, method: "get", params });
}

// 预览 POST 请求
export function previewServicePostApi(url, data) {
  return request({ url, method: "post", data });
}

// 分页查询某接口授权用户列表
export function getUserListByApiIdApi(params) {
  return request({ url: "/userapi/userpage", method: "get", params });
}
