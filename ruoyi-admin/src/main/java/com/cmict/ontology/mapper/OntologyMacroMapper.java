package com.cmict.ontology.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.ontology.entity.OntologyMacro;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OntologyMacroMapper extends BaseMapper<OntologyMacro> {

    @Select("SELECT * FROM t_ontology_macro WHERE ds_id = #{dsId} AND deleted = 0 LIMIT 1")
    OntologyMacro selectByDsId(@Param("dsId") String dsId);

    @Delete("DELETE FROM t_ontology_macro WHERE ds_id = #{dsId}")
    int physicalDeleteByDsId(@Param("dsId") String dsId);
}
