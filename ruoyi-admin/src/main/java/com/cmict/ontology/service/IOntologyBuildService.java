package com.cmict.ontology.service;

import com.cmict.ontology.model.dto.OntologyAnalyzeDTO;
import com.cmict.ontology.model.dto.OntologyGenerateDTO;
import com.cmict.dbapi.model.vo.DataSourcePreviewVO;
import com.cmict.ontology.model.vo.OntologyChatSessionVO;
import com.cmict.ontology.model.vo.SchemaReadyVO;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface IOntologyBuildService {

    SchemaReadyVO checkSchemaReady(String dsId);

    OntologyChatSessionVO getSession(String dsId);

    DataSourcePreviewVO scannedInventory(String dsId);

    SseEmitter analyzeStream(OntologyAnalyzeDTO dto);

    SseEmitter generateStream(OntologyGenerateDTO dto);
}
