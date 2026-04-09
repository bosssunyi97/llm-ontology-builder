本分支为ruoyi官方springboot3分支 + 指标平台重构版本


智能问数 langGraph 流程：

问数流程对应步骤：
Node1：Question Rewrite（问题标准化）
Node2：Skill Selection （Skill选择）
Node3：SQL Planning （先做逻辑规划，SQL准确率会提升非常多）
Node4：SQL Generation（真正生成SQL）
Node5：SQL Critic（SQL审查 - LangGraph4j 最值得发挥的地方 ）
       第二个angent检查第一个sql：
       字段是否存在
       group by 是否完整
       join 是否合理
       是否可能空结果
Node6: 执行sql
Node7: 结果解释 （将sql执行结果和用户问题发送给大模型进行解释）


ai-query/
├── state/
│   └── QueryState.java
├── node/
│   ├── RewriteQuestionNode.java
│   ├── SkillSelectNode.java
│   ├── SqlPlanNode.java
│   ├── SqlGenerateNode.java
│   ├── SqlReviewNode.java
│   ├── SqlExecuteNode.java
│   └── AnswerSummaryNode.java
├── graph/
│   └── QueryGraphBuilder.java