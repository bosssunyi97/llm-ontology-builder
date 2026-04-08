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

// 元数据 AI 抽取
export function extractMetadataApi(data) {
  return request({
    url: "/agent/datasource/metadata/extract",
    method: "post",
    data
  });
}
