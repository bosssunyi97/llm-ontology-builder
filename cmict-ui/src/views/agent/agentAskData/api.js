import request from "@/utils/request";

// 数据源列表
export function dataSourceList() {
  return request({
    url: "/datasource/list",
    method: "get"
  });
}

// 非流式问数（保留调试用）
export function askDataString(data) {
  return request({
    url: "/ai/ask/data/string",
    method: "post",
    data
  });
}
