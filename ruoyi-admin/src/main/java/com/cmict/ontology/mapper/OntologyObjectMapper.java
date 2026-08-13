package com.cmict.ontology.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.ontology.entity.OntologyObject;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface OntologyObjectMapper extends BaseMapper<OntologyObject> {

    @Delete("DELETE FROM t_ontology_object WHERE ds_id = #{dsId}")
    int physicalDeleteByDsId(@Param("dsId") String dsId);
}
