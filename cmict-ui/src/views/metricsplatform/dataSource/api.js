// 数据源管理请求（Vue2 + element-ui 项目）
import request from "@/utils/request";

// 获取数据源列表（分页）
export function getDataSourceApi(params) {
  return request({
    url: "/datasource/page",
    method: "get",
    params
  });
}

// 新增数据源
export function addDataSourceApi(data) {
  return request({
    url: "/datasource/add",
    method: "post",
    data
  });
}

// 更新数据源
export function updateDataSourceApi(data) {
  return request({
    url: "/datasource/update",
    method: "post",
    data
  });
}

// 获取数据库列表（历史接口，保留）
export function getDatabaseListApi() {
  return request({
    url: "/datasource/db-type/list",
    method: "get"
  });
}

// 获取数据源详情
export function getDataSourceDetailApi(params) {
  return request({
    url: "/datasource/detail",
    method: "get",
    params
  });
}

// 数据源测试连接（提交表单参数）
export function testDataSourceApi(data) {
  return request({
    url: "/datasource/test",
    method: "post",
    data
  });
}

// 删除数据源
export function deleteDataSourceApi(data) {
  return request({
    url: "/datasource/delete",
    method: "post",
    data
  });
}

// 字典项列表（用于 db_type）
export function dictDataList() {
  return request({
    url: "/system/dict/data/type/db_type",
    method: "get"
  });
}

// 传数据源 id 的连通测试
export function connectivityTest(data) {
  return request({
    url: "/datasource/connection",
    method: "post",
    data
  });
}

// 扫描数据源对象
export function scanDataSourceObjectApi(data) {
  return request({
    url: "/datasource/object/scan",
    method: "post",
    timeout: 600000,
    data
  });
}

// 异步扫描（立即返回 taskId）
export function scanDataSourceObjectAsyncApi(data) {
  return request({
    url: "/datasource/object/scan/async",
    method: "post",
    timeout: 60000,
    data
  });
}

// 查询扫描进度
export function getDataSourceObjectScanProgressApi(params) {
  return request({
    url: "/datasource/object/scan/progress",
    method: "get",
    timeout: 30000,
    params
  });
}

// 清空数据源扫描结果
export function clearDataSourceObjectApi(data) {
  return request({
    url: "/datasource/object/clear",
    method: "post",
    data
  });
}

export function previewDataSourceObjectApi(params) {
  return request({
    url: "/datasource/object/preview",
    method: "get",
    timeout: 60000,
    params
  });
}

export function inventoryDataSourceObjectApi(params) {
  return request({
    url: "/datasource/object/inventory",
    method: "get",
    params
  });
}

// 分页查询数据源对象
export function pageDataSourceObjectApi(params) {
  return request({
    url: "/datasource/object/page",
    method: "get",
    params
  });
}

// 获取数据源对象详情
export function getDataSourceObjectDetailApi(params) {
  return request({
    url: "/datasource/object/detail",
    method: "get",
    params
  });
}

// 更新数据源对象
export function updateDataSourceObjectApi(data) {
  return request({
    url: "/datasource/object/update",
    method: "post",
    data
  });
}

// 更新数据源对象属性
export function updateDataSourceObjectPropertyApi(data) {
  return request({
    url: "/datasource/object/property/update",
    method: "post",
    data
  });
}
