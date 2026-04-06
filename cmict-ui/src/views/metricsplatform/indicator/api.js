// 指标定义/数据挂接 API（Vue2 + element-ui 项目）
import request from "@/utils/request";

// ===================== 指标定义（metric） =====================
export function metricPage(params) {
  return request({
    url: "/api/metric/page",
    method: "get",
    params
  });
}

export function metricAdd(data) {
  return request({
    url: "/api/metric/add",
    method: "post",
    data
  });
}

export function metricDetail(params) {
  return request({
    url: "/api/metric/detail",
    method: "get",
    params
  });
}

export function metricUpdate(data) {
  return request({
    url: "/api/metric/update",
    method: "post",
    data
  });
}

export function metricDelete(data) {
  return request({
    url: "/api/metric/delete",
    method: "post",
    data
  });
}

export function metricDataSourceEnums() {
  return request({
    url: "/api/metric/data-source-enums",
    method: "get"
  });
}

export function metricTypeEnums() {
  return request({
    url: "/api/metric/metric-type-enums",
    method: "get"
  });
}

// ===================== 数据挂接（indicator-databinding） =====================
export function databindingPage(params) {
  return request({
    url: "/indicator-databinding/page",
    method: "get",
    params
  });
}

export function databindingAdd(data) {
  return request({
    url: "/indicator-databinding/add",
    method: "post",
    data
  });
}

export function databindingDetail(params) {
  return request({
    url: "/indicator-databinding/detail",
    method: "get",
    params
  });
}

export function databindingUpdate(data) {
  return request({
    url: "/indicator-databinding/update",
    method: "post",
    data
  });
}

export function databindingDelete(data) {
  return request({
    url: "/indicator-databinding/delete",
    method: "post",
    data
  });
}

export function resultTypeEnum() {
  return request({
    url: "/api-info/result-type/list",
    method: "get"
  });
}

export function dataSourceList() {
  return request({
    url: "/datasource/list",
    method: "get"
  });
}

export function paramFieldTypeList() {
  return request({
    url: "/api-info/param-field-type/list",
    method: "get"
  });
}
