// 主题目录（服务目录）管理 API（Vue2 + element-ui）
import request from "@/utils/request";

// 查询（树形结构）
export function getCatalogTreeApi() {
  return request({
    url: "/api-catalog/tree",
    method: "get"
  });
}

// 新建
export function addCatalogApi(data) {
  return request({
    url: "/api-catalog/add",
    method: "post",
    data
  });
}

// 修改
export function editCatalogApi(data) {
  return request({
    url: "/api-catalog/edit",
    method: "post",
    data
  });
}

// 删除
export function deleteCatalogApi(data) {
  return request({
    url: "/api-catalog/delete",
    method: "post",
    data
  });
}

// 调整目录排序（direction: "UP" | "DOWN"）
export function moveCatalogApi(data) {
  return request({
    url: "/api-catalog/move",
    method: "post",
    data
  });
}

// 分页查询（如果你后续需要列表页，可用这个）
export function pageCatalogApi(params) {
  return request({
    url: "/api-catalog/page",
    method: "get",
    params
  });
}
