package com.cmict.model.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.model.entity.ModelChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 对话会话 Mapper
 */
@Mapper
public interface ModelChatSessionMapper extends BaseMapper<ModelChatSession> {

    @Select("SELECT * FROM model_chat_session WHERE session_id = #{sessionId} LIMIT 1")
    ModelChatSession selectBySessionId(@Param("sessionId") String sessionId);
}
