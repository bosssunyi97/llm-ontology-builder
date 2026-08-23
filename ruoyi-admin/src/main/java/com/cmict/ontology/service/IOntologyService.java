package com.cmict.ontology.service;

import com.cmict.ontology.model.dto.OntologyDeleteDTO;
import com.cmict.ontology.model.dto.OntologyObjectUpdateDTO;
import com.cmict.ontology.model.dto.OntologyPublishDTO;
import com.cmict.ontology.model.vo.OntologyDetailVO;
import com.cmict.ontology.model.vo.OntologyExistsVO;
import com.cmict.ontology.model.vo.OntologyObjectVO;
import com.cmict.ontology.model.vo.OntologyPublishedVO;

import java.util.List;

public interface IOntologyService {

    OntologyExistsVO exists(String dsId);

    OntologyDetailVO getDetail(String dsId);

    Object getMacroJson(String dsId);

    OntologyObjectVO getObject(String dsId, String objectCode);

    boolean updateObject(OntologyObjectUpdateDTO dto);

    boolean deleteByDsId(OntologyDeleteDTO dto);

    boolean publish(OntologyPublishDTO dto);

    boolean unpublish(OntologyPublishDTO dto);

    List<OntologyPublishedVO> listPublished();

    /** 持久化生成结果（宏观 + 微观） */
    String persistGeneratedOntology(String dsId, Long modelId, String ontologyJson);
}
