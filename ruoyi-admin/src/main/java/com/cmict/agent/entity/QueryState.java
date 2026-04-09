package com.cmict.agent.entity;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class QueryState {

    @Schema(description = "ID")
    private String dsId;

    @Schema(description = "数据源名称")
    private String dsName;

    @Schema(description = "数据库类型")
    private String dbType;

    // 用户原始问题
    private String question;

    // 标准化问题
    private String rewrittenQuestion;

    // 选中的 skills
    private List<MetadataSkill> selectedSkills;

    // SQL规划
    private String sqlPlan;

    // SQL
    private String sql;

    // SQL审查结果
    private Boolean sqlPass;

    // SQL问题描述
    private String sqlReviewComment;

    // SQL执行结果
    private List<Map<String, Object>> sqlResult;

    // 最终回答
    private String finalAnswer;

    // 重试次数（避免死循环）
    private Integer retryCount = 0;
}
