package com.cmict.ontology.app.service;

import com.cmict.ontology.app.model.dto.OntologyAppObjectsDTO;
import com.cmict.ontology.app.model.dto.OntologyAppSqlDTO;
import com.cmict.ontology.app.model.vo.OntologyAppObjectsVO;
import com.cmict.ontology.app.model.vo.OntologyAppSqlVO;

import java.util.Map;

public interface IOntologyAppService {

    byte[] buildConnectorZip(String dsId, String publicBaseUrl);

    String connectorFileName(String dsId);

    void rotateCredential(String dsId);

    OntologyAppObjectsVO getObjects(String authorization, OntologyAppObjectsDTO dto);

    OntologyAppSqlVO executeSql(String authorization, OntologyAppSqlDTO dto);

    Object handleMcp(String authorization, Map<String, Object> rpc);
}
