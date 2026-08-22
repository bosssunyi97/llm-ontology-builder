package com.cmict.ontology.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.ontology.entity.OntologyBuildMaterial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface OntologyBuildMaterialMapper extends BaseMapper<OntologyBuildMaterial> {

    @Select("SELECT * FROM t_ontology_build_material WHERE ds_id = #{dsId} AND deleted = 0 ORDER BY create_time ASC")
    List<OntologyBuildMaterial> listByDsId(@Param("dsId") String dsId);

    @Select("SELECT COUNT(1) FROM t_ontology_build_material WHERE ds_id = #{dsId} AND deleted = 0")
    int countByDsId(@Param("dsId") String dsId);

    @Update("UPDATE t_ontology_build_material SET deleted = 1 WHERE id = #{id} AND ds_id = #{dsId} AND deleted = 0")
    int logicDelete(@Param("id") String id, @Param("dsId") String dsId);
}
