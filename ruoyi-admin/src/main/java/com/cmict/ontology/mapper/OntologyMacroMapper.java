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

    /** 版本预留：默认优先，否则按更新时间 / version_seq 取最新 */
    @Select("SELECT * FROM t_ontology_macro WHERE ds_id = #{dsId} AND deleted = 0 "
            + "ORDER BY is_default DESC, update_time DESC, version_seq DESC LIMIT 1")
    OntologyMacro selectActiveByDsId(@Param("dsId") String dsId);

    @Delete("DELETE FROM t_ontology_macro WHERE ds_id = #{dsId}")
    int physicalDeleteByDsId(@Param("dsId") String dsId);
}
