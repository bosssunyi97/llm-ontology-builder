package com.cmict.ontology.util;

/**
 * Ontology JSON contract aligned with doc/ontology standards.
 * Injected into Worker / Merger prompts.
 */
public final class OntologySchemaContract {

    private OntologySchemaContract() {
    }

    /** Worker output: object-level docs + domain/relation drafts */
    public static String workerContract() {
        return """
                【输出契约：Worker 片段 JSON，只输出一个 JSON 对象】
                {
                  "domains":[{"id":"snake_case域id","name":"中文域名","description":"..."}],
                  "objectDocs":[
                    {
                      "ontologyVersion":"1.0",
                      "object":{
                        "id":"PascalCase对象id",
                        "type":"Object",
                        "name":"中文名",
                        "domainId":"对应domains.id",
                        "description":"业务描述",
                        "semantic":{"businessDefinition":"...","synonyms":["同义词"]},
                        "grounding":{
                          "schema":"库名或schema",
                          "primaryTable":"真实表名",
                          "primaryKey":{"property":"属性id","column":"列名"},
                          "businessKey":{"property":"属性id","column":"列名"}
                        },
                        "properties":[
                          {
                            "id":"snake_case属性id",
                            "name":"中文属性名",
                            "role":"IDENTIFIER|BUSINESS_KEY|ATTRIBUTE|DIMENSION|MEASURE|TIME|STATUS",
                            "semantic":{"description":"...","synonyms":[]},
                            "valueMapping":{"CODE":"中文标签"},
                            "physical":{
                              "table":"真实表名","column":"真实列名","dataType":"varchar|bigint|...",
                              "length":null,"nullable":true,"autoIncrement":false
                            },
                            "constraints":{}
                          }
                        ],
                        "rules":{"defaultFilter":"","deletedField":"","deletedValue":""}
                      },
                      "relations":[
                        {
                          "id":"关系id",
                          "type":"Relation",
                          "name":"中文关系名",
                          "description":"...",
                          "targetObject":{"objectId":"目标对象id","name":"目标中文名"},
                          "cardinality":"1:1|1:N|N:1|N:N",
                          "grounding":{
                            "type":"FK|BUSINESS_KEY",
                            "source":{"table":"t","column":"c"},
                            "target":{"table":"t2","column":"c2"}
                          }
                        }
                      ],
                      "actions":[
                        {"id":"action_id","type":"Action","name":"动作名","description":"..."}
                      ]
                    }
                  ],
                  "macroRelations":[
                    {
                      "id":"关系id","type":"Relation","name":"中文名","description":"...",
                      "source":{"objectId":"A"},"target":{"objectId":"B"},
                      "cardinality":"1:N",
                      "grounding":{"type":"FK|BUSINESS_KEY","source":{"table":"t","column":"c"},"target":{"table":"t2","column":"c2"}}
                    }
                  ],
                  "macroActions":[
                    {"id":"action_id","type":"Action","name":"动作名","description":"...","domainId":"域id","inputs":["对象id"],"outputs":["对象id"]}
                  ]
                }
                硬性规则：
                1. object.type 必须是 "Object"；relation.type 必须是 "Relation"；action.type 必须是 "Action"
                2. grounding.primaryTable / physical.table/column 必须来自给定 Schema，禁止编造
                3. properties 必须覆盖 Schema 中该表给出的全部列，禁止省略主键、外键、业务键、状态、时间、删除标记及任何业务字段；role 只能取枚举值
                4. Schema / 样例中的 enum=、inferredEnum= 必须写入对应列的 valueMapping（{"码值":"含义"}）；禁止丢掉用户或抽样得到的枚举
                5. 一张业务主表通常对应一个 objectDoc；纯字典/日志表可跳过或并入相关对象说明
                6. 只输出 JSON，不要 Markdown 围栏，不要解释文字
                """;
    }

    /** Merger 只输出轻量宏观视图，禁止输出 objectDocs / properties */
    public static String mergerContract() {
        return """
                【输出契约：Merger 宏观润色 JSON，只输出一个轻量 JSON 对象】
                {
                  "ontologyVersion":"1.0",
                  "metadata":{
                    "id":"本体id","name":"本体中文名","description":"...",
                    "database":{"dataSourceId":"数据源id","type":"mysql|postgresql|...","schema":"schema名"},
                    "provenance":{"source":"AI_GENERATED","modelId":"模型id","confidence":0.9,"status":"DRAFT"}
                  },
                  "domains":[{"id":"域id","name":"域名","description":"..."}],
                  "objects":[
                    {"id":"对象id","name":"中文名","type":"Object","domainId":"域id","description":"...","table":"主表名"}
                  ],
                  "relations":[
                    {
                      "id":"关系id","type":"Relation","name":"中文名","description":"...",
                      "source":{"objectId":"A"},"target":{"objectId":"B"},
                      "cardinality":"1:1|1:N|N:1|N:N",
                      "grounding":{"type":"FK|BUSINESS_KEY","source":{"table":"t","column":"c"},"target":{"table":"t2","column":"c2"}}
                    }
                  ],
                  "actions":[
                    {"id":"action_id","type":"Action","name":"动作名","description":"...","domainId":"域id","inputs":["对象id"],"outputs":["对象id"]}
                  ],
                  "statistics":{"objectCount":0,"relationCount":0,"actionCount":0,"domainCount":0}
                }
                硬性规则：
                1. 只输出宏观轻量字段：ontologyVersion/metadata/domains/objects/relations/actions/statistics
                2. 禁止输出 objectDocs、properties、grounding.primaryKey 等微观字段
                3. objects[] 仅含 id/name/type/domainId/description/table
                4. relations[].source/target 必须是 {"objectId":"..."}
                5. 不要发明新的对象 id；可润色中文名、描述、关系名，可去掉明显重复关系
                6. 只输出 JSON，不要 Markdown，不要解释文字
                """;
    }
}
