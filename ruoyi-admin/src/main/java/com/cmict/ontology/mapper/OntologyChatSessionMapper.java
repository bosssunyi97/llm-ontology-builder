package com.cmict.ontology.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.ontology.entity.OntologyChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface OntologyChatSessionMapper extends BaseMapper<OntologyChatSession> {
    @Select("SELECT * FROM t_ontology_chat_session WHERE ds_id = #{dsId} AND deleted = 0 LIMIT 1")
    OntologyChatSession selectByDsId(@Param("dsId") String dsId);
}
