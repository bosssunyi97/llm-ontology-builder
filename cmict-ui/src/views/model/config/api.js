import request from "@/utils/request";

// 分页查询
export function modelConfigPage(params) {
  return request({
    url: "/model/config/page",
    method: "get",
    params
  });
}

// 查询所有启用模型（下拉用）
export function modelConfigList(params) {
  return request({
    url: "/model/config/list",
    method: "get",
    params
  });
}

// 查询详情
export function modelConfigDetail(params) {
  return request({
    url: "/model/config/detail",
    method: "get",
    params
  });
}

// 新增
export function modelConfigAdd(data) {
  return request({
    url: "/model/config/add",
    method: "post",
    data
  });
}

// 更新
export function modelConfigUpdate(data) {
  return request({
    url: "/model/config/update",
    method: "post",
    data
  });
}

// 删除
export function modelConfigDelete(params) {
  return request({
    url: "/model/config/delete",
    method: "post",
    params
  });
}
