package com.cmict.agent;

import com.cmict.agent.entity.MetadataSkill;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SkillTools {


    @Tool(description = "根据用户问题搜索最相关的 Skill（表知识包）")
    public List<MetadataSkill> searchSkills(
            @ToolParam(description = "用户问题") String query) {
        return null;   // 实现全文搜索或标签匹配
    }
}
