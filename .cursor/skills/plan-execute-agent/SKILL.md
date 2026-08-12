---
name: plan-execute-agent
description: >
  按项目 Plan-and-Execute 规范实现或改造 Spring AI + LangGraph4j Agent（Planner/Executor/Replanner、
  threadId 多轮、流式对话、滑动窗口）。Use when implementing agent graphs, chat APIs, or vibe coding agent features.
---

# Plan-and-Execute Agent

## 何时使用

- 从零或改造 Agent 编排（Plan-and-Execute）
- 实现 `/api/chat`、多轮 `threadId`、流式输出
- 调整 Planner / Executor / Replanner 节点语义

## 强制约束（摘要）

1. **技术栈锁定**：Java 21、Spring Boot 4.x、Spring AI、LangGraph4j（禁止 LangChain4j 主编排）
2. **图拓扑**：`START → planner → executor → replanner`，`response` 非空结束，否则回 executor
3. **多轮**：MemorySaver + `threadId`；对话接口默认流式
4. **上下文**：滑动窗口 + 可选摘要，禁止整段历史无截断塞进 LLM
5. **包位置**：AI/Agent/Skill 相关代码写在 `com.cmict.dbapi.agent`

## 完整规范

详细节点行为、Prompt、API、实现顺序见 [reference.md](reference.md)。
