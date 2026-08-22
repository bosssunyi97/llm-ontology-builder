package com.cmict.ontology.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.ontology.entity.OntologyObject;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OntologyObjectMapper extends BaseMapper<OntologyObject> {

    @Select("SELECT * FROM t_ontology_object WHERE ds_id = #{dsId} AND object_code = #{objectCode} AND deleted = 0 LIMIT 1")
    OntologyObject selectByDsAndCode(@Param("dsId") String dsId, @Param("objectCode") String objectCode);

    @Delete("DELETE FROM t_ontology_object WHERE ds_id = #{dsId}")
    int physicalDeleteByDsId(@Param("dsId") String dsId);
}
