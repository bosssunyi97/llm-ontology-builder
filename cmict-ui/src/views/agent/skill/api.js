import request from "@/utils/request";

// 分页查询
export function skillPage(params) {
  return request({
    url: "/agent/skill/page",
    method: "get",
    params
  });
}

// 查询详情
export function skillDetail(params) {
  return request({
    url: "/agent/skill/detail",
    method: "get",
    params
  });
}

// 更新
export function skillUpdate(data) {
  return request({
    url: "/agent/skill/update",
    method: "post",
    data
  });
}

// 删除
export function skillDelete(data) {
  return request({
    url: "/agent/skill/delete",
    method: "post",
    data
  });
}

// 数据源列表（用于下拉筛选）
export function dataSourceList() {
  return request({
    url: "/datasource/list",
    method: "get"
  });
}
