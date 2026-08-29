package com.cmict.ontology.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.ontology.entity.OntologyChatSession;
import com.cmict.ontology.entity.OntologyChatStep;
import com.cmict.ontology.mapper.OntologyChatSessionMapper;
import com.cmict.ontology.mapper.OntologyChatStepMapper;
import com.cmict.ontology.model.vo.OntologyChatSessionVO;
import com.cmict.ontology.service.IOntologyChatTraceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OntologyChatTraceServiceImpl implements IOntologyChatTraceService {

    private final OntologyChatSessionMapper sessionMapper;
    private final OntologyChatStepMapper stepMapper;

    @Override
    public OntologyChatSessionVO getSession(String dsId) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session == null) {
            return null;
        }
        return toVo(session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OntologyChatSessionVO ensureSession(String dsId, Long modelId) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        Date now = new Date();
        if (session == null) {
            session = new OntologyChatSession();
            session.createDefaultInfo();
            session.setDsId(dsId);
            session.setModelId(modelId);
            session.setCreator(AuthInfoUtil.getNickName());
            session.setModifier(session.getCreator());
            session.setCreateTime(now);
            session.setUpdateTime(now);
            sessionMapper.insert(session);
        } else if (modelId != null) {
            session.setModelId(modelId);
            session.setUpdateTime(now);
            sessionMapper.updateById(session);
        }
        return toVo(session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveSelectedTables(String dsId, Long modelId, String selectedTablesJson) {
        ensureSession(dsId, modelId);
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session == null) {
            return;
        }
        session.setSelectedTablesJson(selectedTablesJson);
        session.setUpdateTime(new Date());
        sessionMapper.updateById(session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAnalyzeResult(String dsId, Long modelId, String thinking, String content) {
        OntologyChatSessionVO vo = ensureSession(dsId, modelId);
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        String safeThinking = StrUtil.nullToEmpty(thinking);
        String safeContent = StrUtil.nullToEmpty(content);
        if (StrUtil.isBlank(safeContent) && StrUtil.isNotBlank(safeThinking)) {
            safeContent = safeThinking;
        }
        session.setAnalyzeThinking(safeThinking);
        session.setAnalyzeContent(safeContent);
        session.setStatus("ANALYZED");
        session.setModelId(modelId);
        session.setModifier(AuthInfoUtil.getNickName());
        session.setUpdateTime(new Date());
        sessionMapper.updateById(session);

        stepMapper.deleteBySessionAndPhase(session.getId(), "analyze");
        stepMapper.deleteBySessionAndPhase(session.getId(), "generate");
        upsertStep(dsId, "analyze", "analyze", "开始分析", "success", safeThinking, safeContent, null, 0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void beginGenerate(String dsId, Long modelId, String userNote) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session == null) {
            ensureSession(dsId, modelId);
            session = sessionMapper.selectByDsId(dsId);
        }
        session.setModelId(modelId);
        session.setUserNote(userNote);
        session.setStatus("GENERATING");
        session.setUpdateTime(new Date());
        sessionMapper.updateById(session);
        stepMapper.deleteBySessionAndPhase(session.getId(), "generate");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void upsertStep(String dsId, String phase, String stepId, String title, String status,
                           String thinking, String content, Object result, int sortNo) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session == null) {
            ensureSession(dsId, null);
            session = sessionMapper.selectByDsId(dsId);
        }
        OntologyChatStep row = stepMapper.findOne(session.getId(), phase, stepId);
        Date now = new Date();
        if (row == null) {
            row = new OntologyChatStep();
            row.createDefaultInfo();
            row.setSessionId(session.getId());
            row.setDsId(dsId);
            row.setPhase(phase);
            row.setStepId(stepId);
            row.setTitle(title);
            row.setSortNo(sortNo);
            row.setCreateTime(now);
            row.setUpdateTime(now);
            row.setStatus(status);
            row.setThinking(thinking);
            row.setContent(content);
            row.setResultJson(result == null ? null : (result instanceof String s ? s : JSONUtil.toJsonStr(result)));
            stepMapper.insert(row);
        } else {
            if (StrUtil.isNotBlank(title)) row.setTitle(title);
            if (StrUtil.isNotBlank(status)) row.setStatus(status);
            if (thinking != null) row.setThinking(thinking);
            if (content != null) row.setContent(content);
            if (result != null) {
                row.setResultJson(result instanceof String s ? s : JSONUtil.toJsonStr(result));
            }
            row.setUpdateTime(now);
            stepMapper.updateById(row);
        }
    }

    @Override
    public void markGenerated(String dsId) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session == null) return;
        session.setStatus("GENERATED");
        session.setUpdateTime(new Date());
        sessionMapper.updateById(session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void resetAfterOntologyDeleted(String dsId) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session == null) {
            return;
        }
        stepMapper.deleteBySessionAndPhase(session.getId(), "generate");
        if (StrUtil.isNotBlank(session.getAnalyzeContent())) {
            session.setStatus("ANALYZED");
        } else {
            session.setStatus("DRAFT");
        }
        session.setUpdateTime(new Date());
        sessionMapper.updateById(session);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearByDsId(String dsId) {
        OntologyChatSession session = sessionMapper.selectByDsId(dsId);
        if (session != null) {
            stepMapper.deleteBySessionAndPhase(session.getId(), "analyze");
            stepMapper.deleteBySessionAndPhase(session.getId(), "generate");
            sessionMapper.deleteById(session.getId());
        }
        stepMapper.deleteByDsId(dsId);
    }

    private OntologyChatSessionVO toVo(OntologyChatSession session) {
        OntologyChatSessionVO vo = new OntologyChatSessionVO();
        vo.setSessionId(session.getId());
        vo.setDsId(session.getDsId());
        vo.setModelId(session.getModelId());
        vo.setStatus(session.getStatus());
        String thinking = session.getAnalyzeThinking();
        String content = session.getAnalyzeContent();
        // 读时兜底：旧会话只有思考没有回答时，用思考作为可展示/可生成的回答
        if (StrUtil.isBlank(content) && StrUtil.isNotBlank(thinking)) {
            content = thinking;
        }
        vo.setAnalyzeThinking(thinking);
        vo.setAnalyzeContent(content);
        vo.setUserNote(session.getUserNote());
        vo.setSelectedTablesJson(session.getSelectedTablesJson());
        vo.setTargetMacroId(session.getTargetMacroId());
        vo.setUpdateTime(session.getUpdateTime());
        vo.setSteps(stepMapper.listBySessionId(session.getId()));
        return vo;
    }
}
