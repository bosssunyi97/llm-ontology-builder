import request from "@/utils/request";

/** Schema 是否已抽取（数据源扫描完成） */
export function getSchemaReady(params) {
  return request({
    url: "/ontology/build/schema-ready",
    method: "get",
    params
  });
}

/** 是否已有本体 */
export function ontologyExists(params) {
  return request({
    url: "/ontology/exists",
    method: "get",
    params
  });
}

/** 删除本体 */
export function deleteOntology(data) {
  return request({
    url: "/ontology/delete",
    method: "delete",
    data
  });
}

/** 宏观本体（拓扑图） */
export function getOntologyMacro(params) {
  return request({
    url: "/ontology/macro",
    method: "get",
    params
  });
}

/** 对象级本体 */
export function getOntologyObject(params) {
  return request({
    url: "/ontology/object",
    method: "get",
    params
  });
}

/** 更新对象级本体 */
export function updateOntologyObject(data) {
  return request({
    url: "/ontology/object",
    method: "put",
    data
  });
}

/** 发布本体 */
export function publishOntology(data) {
  return request({
    url: "/ontology/publish",
    method: "post",
    data
  });
}

/** 取消发布本体 */
export function unpublishOntology(data) {
  return request({
    url: "/ontology/unpublish",
    method: "post",
    data
  });
}

/** 已发布本体列表 */
export function listPublishedOntology() {
  return request({
    url: "/ontology/published",
    method: "get"
  });
}

/** 下载连接器 zip */
export function ontologyConnectorUrl(dsId, publicBaseUrl) {
  return "/ontology/app/connector?dsId=" + encodeURIComponent(dsId)
    + "&publicBaseUrl=" + encodeURIComponent(publicBaseUrl || "");
}

/** 更新连接器凭证（会使已发放连接器失效） */
export function rotateOntologyCredential(data) {
  return request({
    url: "/ontology/app/credential",
    method: "post",
    data
  });
}
