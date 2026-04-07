import request from "@/utils/request";

// 分页查询
export function promptPage(params) {
  return request({
    url: "/agent/prompt/page",
    method: "get",
    params
  });
}

// 查询详情
export function promptDetail(params) {
  return request({
    url: "/agent/prompt/detail",
    method: "get",
    params
  });
}

// 新增
export function promptAdd(data) {
  return request({
    url: "/agent/prompt/add",
    method: "post",
    data
  });
}

// 更新
export function promptUpdate(data) {
  return request({
    url: "/agent/prompt/update",
    method: "post",
    data
  });
}

// 删除
export function promptDelete(data) {
  return request({
    url: "/agent/prompt/delete",
    method: "post",
    data
  });
}
