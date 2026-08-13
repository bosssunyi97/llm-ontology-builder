import request from "@/utils/request";

/** Schema �Ƿ��ѳ�ȡ������Դɨ����ɣ� */
export function getSchemaReady(params) {
  return request({
    url: "/ontology/build/schema-ready",
    method: "get",
    params
  });
}

/** �Ƿ����б��� */
export function ontologyExists(params) {
  return request({
    url: "/ontology/exists",
    method: "get",
    params
  });
}

/** ɾ������ */
export function deleteOntology(data) {
  return request({
    url: "/ontology/delete",
    method: "delete",
    data
  });
}

/** ��۱��壨����ͼ�� */
export function getOntologyMacro(params) {
  return request({
    url: "/ontology/macro",
    method: "get",
    params
  });
}
