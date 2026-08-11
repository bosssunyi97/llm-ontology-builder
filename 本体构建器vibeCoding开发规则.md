下面是一份**开箱即用**的 Vibe Coding 说明文件（已锁定 **Java 21**）。直接全选复制，保存为项目根目录的 `VIBE_CODING.md` 即可。

---

```markdown
# VIBE_CODING.md
# Spring AI + LangGraph4j · Plan-and-Execute + 多轮对话
# 开箱即用 · Java 21

> 把本文件丢给 Cursor / Claude / Windsurf / Trae 等，直接说：
> 「按 VIBE_CODING.md 从零实现完整可运行项目」
> 要求：一次生成可编译、可启动、可用 curl 验证的代码。

---

## 0. 项目目标（一句话）

用 **Java 21 + Spring Boot 3.3+/3.4+ + Spring AI + LangGraph4j** 实现：

1. **自动任务拆分**：Plan-and-Execute（Planner → Executor → Replanner）
2. **多轮对话**：Checkpointer + `threadId` 持久化状态
3. **超长上下文**：滑动窗口 + 可选摘要，避免撑爆模型

对齐 FastGPT「自动拆任务 + 多轮」能力，但是高代码、可完全掌控。

---

## 1. 技术栈（锁定，勿替换）

| 项 | 版本/选择 |
|----|-----------|
| Java | **21**（必须，启用虚拟线程可选） |
| Spring Boot | 4.x（与 Spring AI 兼容的最新稳定） |
| Spring AI | 2.0.0 或当前稳定 BOM（用 spring-ai-bom） |
| LangGraph4j | 最新稳定版（langgraph4j-bom），使用 **spring-ai** 集成模块 |
| 构建 | Maven |
| 持久化（开发） | redis + mysql + mybatis-plus |
| 持久化（生产预留） | 接口预留 JDBC/Redis Saver，先不强制实现 |
| 模型 | 先接 OpenAI 兼容接口（可配置 base-url，方便换 DeepSeek/通义/Ollama） |

禁止引入 LangChain4j 作为主编排（可用其概念，但编排必须走 LangGraph4j）。
禁止再引入另一套 Agent 框架。

---

## 2. 项目坐标与包结构

```
groupId:    com.example
artifactId: plan-execute-agent
package:    com.example.planexecute

src/main/java/com/example/planexecute/
├── PlanExecuteApplication.java
├── config/
│   ├── AiConfig.java              # ChatModel / ChatClient
│   └── GraphConfig.java           # 编译 Graph + Checkpointer Bean
├── state/
│   ├── PlanExecuteState.java
│   └── PastStep.java
├── node/
│   ├── PlannerNode.java
│   ├── ExecutorNode.java
│   └── ReplannerNode.java
├── graph/
│   └── PlanExecuteGraphFactory.java
├── service/
│   └── ChatService.java           # threadId + invoke
├── web/
│   ├── ChatController.java
│   └── dto/
│       ├── ChatRequest.java
│       └── ChatResponse.java
└── prompt/
    └── Prompts.java               # 三个节点的 system prompt 常量
```

---

## 3. Maven 依赖（pom.xml 关键片段 可拓展）

```xml
<properties>
  <java.version>21</java.version>
  <spring-ai.version>1.0.0</spring-ai.version> <!-- 按当时稳定版调整 -->
  <langgraph4j.version>1.5.0</langgraph4j.version> <!-- 按 Maven Central 最新稳定调整 -->
</properties>

<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>org.springframework.ai</groupId>
      <artifactId>spring-ai-bom</artifactId>
      <version>${spring-ai.version}</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
    <dependency>
      <groupId>org.bsc.langgraph4j</groupId>
      <artifactId>langgraph4j-bom</artifactId>
      <version>${langgraph4j.version}</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
  </dependency>
  <dependency>
    <groupId>org.springframework.ai</groupId>
    <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
  </dependency>
  <!-- LangGraph4j 核心 + Spring AI 集成，按官方模块名调整 -->
  <dependency>
    <groupId>org.bsc.langgraph4j</groupId>
    <artifactId>langgraph4j-core</artifactId>
  </dependency>
  <dependency>
    <groupId>org.bsc.langgraph4j</groupId>
    <artifactId>langgraph4j-spring-ai</artifactId>
  </dependency>
  <!-- 若官方模块名不同，以 langgraph4j GitHub README 为准，保持 spring-ai 集成路径 -->
</dependencies>
```

> 实现时：若 BOM 版本或 artifact 名有变，以 Maven Central / langgraph4j 官方 README 为准，但**不要换技术路线**。

---
## 4. 模型管理功能对齐FastGpt的模型配置，至少能新增LLM、embedding等模型
当用户尝试对话时，如果没有模型就给他提示

---

## 5. State 定义（必须严格按此语义）

```java
// PastStep.java
public record PastStep(String step, String result) {}

// PlanExecuteState.java
// 使用 LangGraph4j 的 Channels / Annotated 方式定义 reducer：
// - messages: append
// - pastSteps: append
// - plan / input / response / summary: 覆盖
public class PlanExecuteState {
  List<Message> messages;   // Spring AI 或 LangGraph4j 兼容的 Message
  String input;             // 本轮用户目标
  List<String> plan;        // 剩余步骤
  List<PastStep> pastSteps; // 已完成
  String response;          // 非空则结束
  String summary;           // 可选：压缩后的历史摘要
}
```

规则：
- `response != null && !response.isBlank()` → 图结束
- 多轮靠 `messages` + Checkpointer 恢复，不要自己写会话表（开发阶段）

---

## 6. 图拓扑（必须一致）

```
START → planner → executor → replanner
                    ↑___________/
                    |  response 为空
                    ↓
                   END   （response 非空）
```

条件边伪代码：

```java
addConditionalEdges("replanner", state ->
  hasText(state.response()) ? "end" : "continue",
  Map.of("end", END, "continue", "executor")
);
```

编译：

```java
var checkpointer = new MemorySaver(); // 开发
CompiledGraph<PlanExecuteState> app = graph.compile(checkpointer);
```

---

## 7. 三个节点行为（必须遵守）

### 7.1 PlannerNode

- **只做**：根据 `input` +（summary 或 最近 messages）输出步骤列表
- **不做**：调用业务工具、写最终回答
- 输出写入 `plan`，清空或保留 `response=null`
- Structured Output 固定 schema：

```json
{ "steps": ["步骤1", "步骤2", "..."] }
```

### 7.2 ExecutorNode

- 取 `plan.get(0)` 作为当前任务
- 实现方式（第一版即可）：
  - 用 ChatClient 根据「当前步骤 + pastSteps 摘要 + 可选 tools」生成该步结果
  - 若后续要接真实 Tool，用 Spring AI `@Tool`，但第一版可无 Tool，纯 LLM 执行
- 输出：
  - `pastSteps` 追加 `(step, result)`
  - `plan` = 原 plan 去掉第 0 个

### 7.3 ReplannerNode

- 输入：`input` + `plan` + `pastSteps` + 可选 `summary`
- Structured Output 二选一：

```json
{ "action": "continue", "steps": ["剩余或修正后的步骤..."] }
```
或
```json
{ "action": "finish", "response": "给用户的完整最终回答" }
```

- `finish` → 写 `response`
- `continue` → 更新 `plan`，`response` 保持空

---

## 8. Prompt 常量（写入 Prompts.java，可微调但勿删约束）

**Planner system：**
```
你是任务规划器。根据用户目标，拆成有序、可执行的步骤列表。
规则：
1. 只输出步骤，不要执行、不要回答最终结果
2. 每步具体、可独立执行
3. 不要包含「总结」「输出报告」类虚步骤（总结由后续节点完成）
4. 简单目标可以只有 1 步
严格按 JSON schema 输出：{"steps":["..."]}
```

**Executor system：**
```
你是步骤执行器。只完成「当前步骤」，基于已提供的过往步骤结果。
规则：
1. 只解决当前步骤，不要做后续步骤
2. 结果要简洁、可被后续步骤使用
3. 不要输出与当前步骤无关的内容
```

**Replanner system：**
```
你是重规划与收尾节点。根据用户原始目标、已完成步骤结果、剩余计划，决定：
- continue：还需要更多步骤（可修改剩余计划）
- finish：已足够回答用户，给出完整最终回答
规则：
1. 信息足够时必须 finish，不要无限拆任务
2. finish 时的 response 必须可直接展示给用户，完整、结构化优先
3. 严格按 JSON schema 输出
```

---

## 9. 多轮对话 API

### 请求

```http
POST /api/chat
Content-Type: application/json

{
  "threadId": "user-001-session-001",
  "message": "帮我对比一下竞品A和B，并给出结论"
}
```

### 响应

```json
{
  "threadId": "user-001-session-001",
  "response": "最终回答...",
  "plan": ["剩余步骤，若已结束可为空"],
  "pastSteps": [{"step":"...","result":"..."}],
  "finished": true
}
```

### ChatService 逻辑

1. 校验 `threadId`、`message` 非空
2. 构造 config：`configurable.thread_id = threadId`
3. 调用 `compiledGraph.invoke(updateMap, config)`
   - updateMap 至少包含本轮 `UserMessage` 与 `input=message`
4. 从最终 State 取 `response / plan / pastSteps` 返回
5. 同一 `threadId` 再次调用必须能读到上次 State（MemorySaver 验证）

---

## 10. 超长上下文策略（必须实现最小版）

在**每次调用 LLM 前**（Planner / Executor / Replanner）：

1. **滑动窗口**：`messages` 只取最近 `app.agent.max-history-messages` 条
2. **pastSteps 截断**：只把最近 `max-past-steps-in-prompt` 条放进 prompt
3. **可选摘要**（最小实现即可）：
   - 若 `messages` 总字符数或估算 token > `summarize-token-threshold`
   - 调用一次 LLM 生成 `summary`，写入 State
   - 之后 prompt 优先用 `summary` + 最近几条原文，而不是全文

不要求第一版上向量库。

---


## 12. 实现顺序（给编码 AI 强制按序）

1. 生成可启动的 Spring Boot 空项目（Java 21）+ 依赖
2. 模型配置 + `AiConfig`（ChatClient 可调用）
3. `PlanExecuteState` + `PastStep` + reducer
4. `Prompts` + 三个 Node（先无真实 Tool）
5. `PlanExecuteGraphFactory` 组图 + MemorySaver 编译
6. `ChatService` + `ChatController` + DTO
7. 滑动窗口（摘要可第二步再加）
8. 用上面两条 curl 自测多轮

每一步保证能编译。不要一次生成无法运行的半成品。



---

## 14. 明确禁止

- 不要改成纯 ReAct 单节点循环冒充 Plan-and-Execute
- 不要自己实现 Checkpoint 存储（开发阶段必须用框架 MemorySaver）
- 不要把完整对话历史无截断地每次送进 LLM
- 不要引入与本 spec 冲突的编排框架
- 不要省略 Replanner（没有重规划就不算完成本需求）

---

## 15. 给编码 AI 的最终指令

请严格按本 `VIBE_CODING.md` 从零生成完整 Maven 项目代码。

约束：
- Java 21
- Spring AI + LangGraph4j Plan-and-Execute 三节点
- MemorySaver + threadId 多轮
- 提供 `/api/chat` 与可运行的配置
- 先保证能跑通，再谈优化

若某依赖 artifact 名称与官网不一致，以官网为准做最小修正，但架构与节点语义不得改变。

开始实现。
```

---

保存为 `VIBE_CODING.md` 后，对 AI 说一句：

**「按项目根目录 VIBE_CODING.md 从零实现完整可运行项目」**

