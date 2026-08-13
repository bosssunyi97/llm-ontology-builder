package com.cmict.ontology.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.ontology.entity.OntologyChatStep;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OntologyChatStepMapper extends BaseMapper<OntologyChatStep> {
    @Select("SELECT * FROM t_ontology_chat_step WHERE session_id = #{sessionId} ORDER BY sort_no ASC, create_time ASC")
    List<OntologyChatStep> listBySessionId(@Param("sessionId") String sessionId);

    @Select("SELECT * FROM t_ontology_chat_step WHERE session_id = #{sessionId} AND phase = #{phase} AND step_id = #{stepId} LIMIT 1")
    OntologyChatStep findOne(@Param("sessionId") String sessionId,
                             @Param("phase") String phase,
                             @Param("stepId") String stepId);

    @Delete("DELETE FROM t_ontology_chat_step WHERE session_id = #{sessionId} AND phase = #{phase}")
    int deleteBySessionAndPhase(@Param("sessionId") String sessionId, @Param("phase") String phase);

    @Delete("DELETE FROM t_ontology_chat_step WHERE ds_id = #{dsId}")
    int deleteByDsId(@Param("dsId") String dsId);
}
