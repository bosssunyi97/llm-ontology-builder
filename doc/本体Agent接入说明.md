# 本体 Agent 接入说明

> 状态：已落地（开放接口 + 生成连接器）  
> 适用对象：要把已发布本体接到 FastGPT、Cursor、WorkBuddy、DSharness 等外部 Agent 的实施同学  
> 相关标准：`doc/本体文件标准和样例/`、`doc/本体文件构建与存储说明.md`

---

## 1. 方案结论

**Skill + MCP 两件套是正确路径，按本文落地即可。**

它和本产品已有原则完全一致：

| 原则 | 在本方案中的落点 |
|------|------------------|
| JSON 是唯一真相源（SSOT） | Skill 里的宏观 MD、MCP 返回的对象明细，都从已发布的 `t_ontology_macro` / `t_ontology_object` **派生**，禁止另存一套可漂移的说明书 |
| 宏观轻、微观重 | Skill 只带宏观世界观（域 / 对象清单 / 关系 / 行动），字段明细按需用 MCP 拉取 |
| 先选对象再写 SQL | Agent 先读 Skill 挑表，再批量取对象级本体，再生成并执行查询 |
| 人机协作、可发布 | 只有「已发布」本体能生成连接器、能被 MCP 访问 |

不采纳的做法：

- 把整份微观本体（全部字段）塞进 Skill —— 表一多必爆上下文
- 在 zip 里打一份独立的「胖 MCP 进程」去连业务库 —— 密钥、网络、版本都难管
- 让外部 Agent 直连业务库 —— 绕开发布态和安全检查

---

## 2. 角色分工

```
┌─────────────────────────────────────────────────────────┐
│  外部 Agent（FastGPT / Cursor / WorkBuddy / DSharness）   │
│                                                         │
│   ① 读 Skill：何时用、MCP 怎么调、宏观对象有哪些          │
│   ② 挑出本题要用的 objectId（= 业务对象 / 物理表）        │
│   ③ 调 MCP → 本体构建平台：批量取对象级明细               │
│   ④ 按明细写 SELECT                                      │
│   ⑤ 调 MCP → 本体构建平台：安全执行 SQL                   │
│   ⑥ 用结果回答用户                                       │
└──────────────────────────▲──────────────────────────────┘
                           │  MCP（薄封装）
                           │  只转发，不存第二份本体
┌──────────────────────────┴──────────────────────────────┐
│  本体构建平台（本系统）                                    │
│   · 已发布宏观 / 微观 JSON                                │
│   · 批量获取对象明细 API                                  │
│   · 动态查询 SQL API（只读 + 安全检查）                    │
│   · 用数据源配置连业务库执行查询                           │
└─────────────────────────────────────────────────────────┘
```

- **Skill**：给 Agent 看的说明书。含 MCP 方法说明 + 该库宏观本体 MD。
- **MCP 服务器**：给 Agent 调的工具。本身不持有本体副本，只调用本平台开放接口。
- **连接器 zip**：一次「生成连接器」打出来的安装包 = Skill 目录 + MCP 配置 + 使用说明。

MCP **由本体构建平台托管**（HTTP / SSE）。zip 里放的是**客户端配置**（地址、鉴权、工具名），不是再拷一份后端。外部 Agent 只需导入配置即可。

---

## 3. 标准调用流程（必遵循）

用户问：「请给我总结一下石家庄今年的矛盾调解事件的整体趋势。」

```
1. Agent 命中本连接器 Skill
2. 读 ontology-macro.md
   - 从对象清单里选出：CaseEvent（案事件）、可能还有 MediationAgreement、统计类对象
   - 从关系里看到案事件 ↔ 当事人 / 调解协议怎么连
3. MCP.get_objects({ dsId, objectCodes: ["CaseEvent", ...] })
   - 拿到每个对象的中文名、同义词、主表、主键/业务键、全部字段及口径
4. Agent 只使用明细里出现过的表名、列名写 SQL
   - 例如按区划/时间聚合今年石家庄案事件数量与状态
5. MCP.execute_sql({ dsId, sql })
   - 平台校验：已发布、只读、单语句、表在本体允许范围内
   - 连该数据源执行，返回行数据
6. Agent 根据结果总结趋势，用业务语言回答
```

**禁止**跳过第 3 步直接猜表名/字段名。  
**禁止**在第 5 步之前把未出现在对象明细里的列写进 SQL。

这与 `doc/本体文件构建与存储说明.md` 第 4 节「两段检索」是同一条路径。

---

## 4. 连接器安装包（生成连接器的产出）

用户在「本体应用」列表对某条**已发布**本体点击「生成连接器」，下载 zip：

```
{ontologyName}-connector.zip
├── README.md                          # 本包使用说明（人类读）
├── skills/
│   └── ontology-{dsKey}/
│       ├── SKILL.md                   # 何时用、调用顺序、MCP 方法
│       └── references/
│           └── ontology-macro.md      # 宏观本体说明书（模板从 JSON 渲染）
└── mcp/
    └── mcp.json                       # 指向平台托管 MCP 的客户端配置
```

约定：

| 项 | 规则 |
|----|------|
| 生成时机 | 仅已发布本体可下载 |
| MD 来源 | 宏观 MD **模板引擎确定性渲染**，不调 LLM 再写一遍 |
| 刷新 | 本体重新发布后建议重新生成 zip（Skill 是发布快照）；凭证不变。只有「更新凭证」才会让旧包鉴权失效 |
| 鉴权 | 每份连接器带独立 token（或绑定该 `dsId` 的访问凭证），写入 `mcp.json`，**不要**写平台管理员账号 |

`mcp.json` 形态示例（Cursor / 通用 MCP 客户端）：

```json
{
  "mcpServers": {
    "ontology-{dsKey}": {
      "url": "https://{ontology-platform-host}/mcp/ontology",
      "headers": {
        "Authorization": "Bearer {connectorToken}"
      }
    }
  }
}
```

FastGPT / 无 MCP 协议的产品：用同一套 HTTP API（见第 6 节），把 Skill 的 MD 当作知识 / System Prompt，把两个方法配成 HTTP 工具即可。能力相同，只是外壳不同。

---

## 5. Skill 写什么

### 5.1 `SKILL.md`（方法 + 流程）

必须让 Agent **不用猜**就会用。建议固定这几段：

1. **何时启用**：用户问该业务库的统计、明细、趋势、名单时使用。
2. **强制流程**：宏观选对象 → `get_objects` → 写 SQL → `execute_sql` → 再回答。
3. **MCP 方法清单**：名称、参数、返回、调用时机。
4. **SQL 纪律**：只能用对象明细中的 `grounding.primaryTable` 与 `properties[].physical.table/column`；Join 优先走宏观 `relations[].grounding`。
5. **指向** `references/ontology-macro.md`。

Cursor 风格 frontmatter 示例：

```yaml
---
name: ontology-mdtj
description: >
  查询矛盾纠纷调解业务库。当用户问案事件、调解、当事人、趋势或统计时使用。
  先读宏观对象再经 MCP 拉取字段明细，只允许执行只读 SQL。
---
```

### 5.2 `ontology-macro.md`（宏观说明书）

只写「选对象」够用的信息，**不写全字段**：

- 本体名称、版本、数据源、发布时间
- 业务域：id / 中文名 / 一句话职责
- 对象清单：`objectId`、中文名、物理表、所属域、简述、同义词（若宏观层有）
- 关系：从哪到哪、基数、关联键类型（FK / BUSINESS_KEY）及两端列
- 行动类：名称与输入输出对象（问流程类问题用）

对象级字段、枚举口径、删除标记等，一律留给 `get_objects`。

---

## 6. 平台开放接口（MCP 背后的真 API）

MCP 工具与 HTTP 一一对应。未发布的 `dsId` 一律拒绝。

### 6.1 批量获取对象明细

**用途**：Agent 已从宏观 MD 选出 1～N 个对象，拉取写 SQL 所需的完整说明书。

| 项 | 值 |
|----|----|
| HTTP | `POST /ontology/app/objects` |
| MCP 工具名 | `get_objects` |

请求：

```json
{
  "dsId": "数据源ID",
  "objectCodes": ["CaseEvent", "CaseParty"]
}
```

响应（每个元素对齐 `ontology-object.schema.json`，可再裁一版给 LLM 的精简字段）：

```json
{
  "dsId": "...",
  "ontologyName": "矛盾纠纷调解本体",
  "published": true,
  "objects": [
    {
      "objectCode": "CaseEvent",
      "objectName": "案事件",
      "domainId": "case_management",
      "objectJson": { }
    }
  ]
}
```

`objectJson` 至少要让 Agent 看得到：

- `object.description` / `object.semantic`
- `object.grounding`（schema、主表、主键、业务键）
- `object.properties[]`（中文名、role、physical.table/column/dataType、口径与同义词）
- 该对象相关的 `relations` / `actions`（便于 Join）

已有单对象接口 `GET /ontology/object?dsId=&objectCode=`，开放层在此之上做：**批量、发布校验、鉴权、对外 DTO**。

建议：单次 `objectCodes` 不超过 10 个，避免一次塞爆上下文。

### 6.2 执行只读 SQL

**用途**：在**该本体绑定的数据源**上执行 Agent 写好的查询，返回行数据。

| 项 | 值 |
|----|----|
| HTTP | `POST /ontology/app/sql` |
| MCP 工具名 | `execute_sql` |

请求：

```json
{
  "dsId": "数据源ID",
  "sql": "SELECT ...",
  "maxRows": 200
}
```

响应：

```json
{
  "columns": ["region_name", "event_cnt"],
  "rows": [
    ["长安区", 120],
    ["裕华区", 98]
  ],
  "rowCount": 2,
  "truncated": false
}
```

执行失败时返回明确原因（语法、越权表、非查询语句等），方便 Agent 改 SQL 再试。

---

## 7. SQL 安全（必须先于「能跑」）

动态 SQL 是本方案唯一高风险点。`execute_sql` **只许查询，默认拒绝一切写操作**。

| 检查 | 要求 |
|------|------|
| 发布态 | `t_ontology_macro.published = 1`，否则 403 |
| 数据源绑定 | 只能打到该本体的 `dsId`，禁止跨库配连接串 |
| 语句类型 | 仅 `SELECT` 或 `WITH ... SELECT` |
| 单语句 | 禁止 `;` 拼接多语句 |
| 禁写 | 拒绝 `INSERT/UPDATE/DELETE/MERGE/REPLACE/DDL/GRANT` 及 `INTO OUTFILE`、`LOAD_FILE` 等 |
| 表白名单 | FROM/JOIN 中的表必须落在该本体 `objects[].table` / `grounding.primaryTable`（及对象明细里声明过的表） |
| 超时 | 服务端 statement timeout（建议默认 10s，可配） |
| 行数 | `maxRows` 上限（建议默认 200，硬顶 1000） |
| 审计 | 记录 dsId、调用方、SQL 摘要、耗时、成败（不要记业务库密码） |

可选加强（第二期）：只允许读从库、按角色限制域、禁止无 WHERE 的大表全扫。

---

## 8. 各端怎么接

### 8.1 Cursor

1. 解压 zip。
2. 将 `skills/ontology-{dsKey}/` 放到项目 `.cursor/skills/` 或个人 skills 目录。
3. 将 `mcp/mcp.json` 合并进 Cursor MCP 配置。
4. 新开对话，用业务问题验证：先选对象，再出 SQL，再出结论。

### 8.2 FastGPT

FastGPT 往往没有 Cursor 同款 Skill/MCP。等价接法：

1. 把 `SKILL.md` + `ontology-macro.md` 做成知识库或 System Prompt。
2. 增加两个 HTTP 工具，指向第 6 节接口，Header 带 connector token。
3. 在应用编排里写死顺序：先选对象 → 调 `get_objects` → 生成 SQL → 调 `execute_sql`。

### 8.3 WorkBuddy / DSharness / 其他

只要能「读一段 MD + 调两个 HTTP」即可。不必等对方原生 MCP。  
对外只承诺：**两个方法 + 一份宏观 MD + Bearer token**。

---

## 9. 已实现入口

| 能力 | 入口 | 鉴权 |
|------|------|------|
| 生成连接器 zip | `GET /ontology/app/connector?dsId=` | 登录用户（本体应用页按钮） |
| 更新连接器凭证 | `POST /ontology/app/credential` | 登录用户（本体应用页按钮） |
| 批量对象明细 | `POST /ontology/app/objects` | 连接器 Bearer token（可匿名） |
| 只读 SQL | `POST /ontology/app/sql` | 连接器 Bearer token（可匿名） |
| MCP JSON-RPC | `POST /ontology/app/mcp` | 连接器 Bearer token（可匿名） |

代码在独立模块 `com.cmict.ontology.app`。SQL 执行复用指标平台 `ISqlExecutingService.queryList`，前面加发布态 / 只读 / 表白名单检查。

连接器凭证存在 `t_ontology_macro.connector_token`。「生成连接器」只打包当前凭证，不轮换；首次生成时若库中为空，会签发一次并写入。「更新凭证」才会轮换，旧 zip 立即失效，需重新生成连接器。取消发布或重新发布不改凭证。

生成连接器时由用户填写平台访问地址（弹窗默认填当前访问域名 + API 前缀），写入 zip 里的 `mcp.json`。

---

## 10. 约束（不要破）

1. **只信已发布 JSON**。Skill MD、MCP 返回值都从库表派生。
2. **宏观在 Skill，微观走 MCP**。不要把全库字段写进 Skill。
3. **SQL 只能用 grounding / physical 里出现的表和列**。
4. **Join 优先走宏观 `relations[].grounding`**。
5. **execute_sql 只读**。问数价值来自查，不来自改库。
6. **一个连接器绑定一个已发布数据源本体**。不要做成「一个 MCP 看见全部库」除非后续单独做目录服务。

---

## 11. 与现有能力的关系

| 已有 | 本方案怎么用 |
|------|----------------|
| `GET /ontology/macro` | 生成宏观 MD 的数据源；也可作 MCP 内部读取 |
| `GET /ontology/object` | 批量接口的单条实现基础（已存在） |
| `GET /ontology/published` | 「本体应用」列表；生成连接器的入口数据 |
| `t_data_source` 连接信息 | `execute_sql` 连业务库，不另配一套账号 |
| 发布标识 `published` | 开放 API 与 zip 的总开关 |

尚未具备、需要新做的只有三块：**连接器打包、批量开放对象接口、带安全检查的只读 SQL 执行 + MCP 托管入口**。

---

## 12. 验收场景

用已发布的矛盾调解本体，在任一已接入 Agent 中提问：

「请给我总结一下石家庄今年的矛盾调解事件的整体趋势」

通过标准：

1. Agent 能从 Skill 指出案事件等对象及对应表。
2. 能看到对 `get_objects` 的调用，且返回字段/口径。
3. 生成的 SQL 为单条 SELECT，表列来自对象明细。
4. `execute_sql` 返回行后，回答里出现基于数据的趋势描述，而不是空泛套话。
5. 对未发布本体、或 `DELETE` SQL，平台拒绝。
