package com.cmict.ontology.service;

import com.cmict.ontology.model.vo.OntologyChatSessionVO;

import java.util.Map;

public interface IOntologyChatTraceService {
    OntologyChatSessionVO getSession(String dsId);

    OntologyChatSessionVO ensureSession(String dsId, Long modelId);

    void saveAnalyzeResult(String dsId, Long modelId, String thinking, String content);

    void saveSelectedTables(String dsId, Long modelId, String selectedTablesJson);

    void beginGenerate(String dsId, Long modelId, String userNote);

    void upsertStep(String dsId, String phase, String stepId, String title, String status,
                    String thinking, String content, Object result, int sortNo);

    void markGenerated(String dsId);

    /** 删除本体后：保留分析结论，清掉生成步骤，状态回 ANALYZED */
    void resetAfterOntologyDeleted(String dsId);

    void clearByDsId(String dsId);
}
