package com.cmict.model.service;

import com.cmict.model.entity.ModelChatMessage;
import com.cmict.model.entity.ModelChatSession;
import com.cmict.model.model.dto.ChatSendDTO;

import java.util.List;
import java.util.Map;

/**
 * 模型对话 Service 接口（支持多轮记忆）
 */
public interface IModelChatService {

    /**
     * 发送消息并获取回复（同步）
     *
     * @param dto 发送参数
     * @return Map，包含 reply（回复内容）、sessionId（会话ID，首次时为新建的ID）
     */
    Map<String, Object> sendMessage(ChatSendDTO dto);

    /**
     * 获取会话列表（当前用户）
     */
    List<ModelChatSession> listSessionsByCurrentUser();

    /**
     * 获取某会话的历史消息
     */
    List<ModelChatMessage> listMessages(String sessionId);

    /**
     * 删除会话及其消息
     */
    boolean deleteSession(String sessionId);

    /**
     * 清除指定模型的 ChatClient 缓存（模型配置更新时调用）
     */
    void invalidateChatClient(Long modelId);
}
