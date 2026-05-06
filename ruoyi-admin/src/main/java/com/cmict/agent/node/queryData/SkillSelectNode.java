package com.cmict.agent.node.queryData;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.agent.entity.MetadataSkill;
import com.cmict.agent.entity.QueryState;
import com.cmict.agent.entity.SysPrompt;
import com.cmict.agent.mapper.MetadataSkillMapper;
import com.cmict.agent.mapper.SysPromptMapper;
import com.cmict.agent.service.LlmService;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class SkillSelectNode {

    private static final String NODE_CODE = "skill_select";

    private final LlmService llmService;

    @Resource
    private SysPromptMapper sysPromptMapper;
    @Resource
    private MetadataSkillMapper metadataSkillMapper;

    public QueryState execute(QueryState state) {
        return executeInternal(state, null);
    }

    public QueryState executeStream(QueryState state, BiConsumer<String, Object> eventConsumer) {
        return executeInternal(state, eventConsumer);
    }

    private QueryState executeInternal(QueryState state, BiConsumer<String, Object> eventConsumer) {
        LambdaQueryWrapper<MetadataSkill> metadataSkillLambdaQueryWrapper = new LambdaQueryWrapper<>();
        metadataSkillLambdaQueryWrapper.eq(MetadataSkill::getDsId, state.getDsId());
        List<MetadataSkill> skills = metadataSkillMapper.selectList(metadataSkillLambdaQueryWrapper);
        if (ObjectUtil.isEmpty(skills)) {
            throw new RuntimeException("未从本数据源中检索到任何skills，请先从数据源管理中进行 AI 分析");
        }

        String skillText = buildSkillText(skills);
        SysPrompt sysPrompt = sysPromptMapper.selectByPromptCode("agent_querydata_skill_select");
        String promptContent = sysPrompt.getPromptContent();
        promptContent += "\n\n\n\n  用户问题：" + state.getQuestion() + "\n";
        String result;
        if (eventConsumer == null) {
            result = llmService.ask(promptContent, skillText);
        } else {
            result = llmService.askStream(promptContent, skillText, chunk -> emitChunk(eventConsumer, chunk));
        }

        JSONObject jsonObject = JSONUtil.parseObj(result);
        List<String> selectedSkillCodes = new ArrayList<>();
        if (jsonObject.containsKey("selected_skills") && ObjectUtil.isNotEmpty(jsonObject.get("selected_skills"))) {
            selectedSkillCodes = jsonObject.get("selected_skills", List.class);
        }
        List<String> finalSelectedSkillCodes = selectedSkillCodes;
        List<MetadataSkill> selectedSkills = skills.stream()
                .filter(s -> finalSelectedSkillCodes.contains(s.getSkillCode()))
                .collect(Collectors.toList());

        state.setSelectedSkills(selectedSkills);

        return state;
    }

    public String buildSkillText(List<MetadataSkill> skills) {
        return skills.stream()
                .map(s -> s.getSkillCode() + ":" + s.getDescription())
                .collect(Collectors.joining("\n"));
    }

    private void emitChunk(BiConsumer<String, Object> eventConsumer, String chunk) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("node", NODE_CODE);
        payload.put("chunk", chunk);
        eventConsumer.accept("llm_chunk", payload);
    }
}