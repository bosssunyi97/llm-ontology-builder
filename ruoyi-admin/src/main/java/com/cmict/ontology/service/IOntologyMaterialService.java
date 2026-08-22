package com.cmict.ontology.service;

import com.cmict.ontology.entity.OntologyBuildMaterial;
import com.cmict.ontology.model.vo.OntologyBuildMaterialVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface IOntologyMaterialService {

    OntologyBuildMaterialVO upload(String dsId, MultipartFile file);

    List<OntologyBuildMaterialVO> list(String dsId);

    boolean delete(String dsId, String id);

    List<OntologyBuildMaterial> listEntities(String dsId);
}
