package com.cmict.model.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.model.entity.ModelChatMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 对话消息 Mapper
 */
@Mapper
public interface ModelChatMessageMapper extends BaseMapper<ModelChatMessage> {

    @Select("SELECT * FROM model_chat_message WHERE session_id = #{sessionId} ORDER BY create_time ASC")
    List<ModelChatMessage> selectBySessionId(@Param("sessionId") String sessionId);
}
