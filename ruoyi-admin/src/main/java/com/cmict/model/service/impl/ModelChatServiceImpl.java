package com.cmict.model.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.model.entity.ModelChatMessage;
import com.cmict.model.entity.ModelChatSession;
import com.cmict.model.entity.ModelConfig;
import com.cmict.model.mapper.ModelChatMessageMapper;
import com.cmict.model.mapper.ModelChatSessionMapper;
import com.cmict.model.model.dto.ChatSendDTO;
import com.cmict.model.service.IModelChatService;
import com.cmict.model.service.IModelConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.ChatMemoryRepository;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型对话 Service 实现
 * 使用 Spring AI 2.0 MessageWindowChatMemory + ChatMemoryRepository（JDBC，持久化到 MySQL）实现多轮记忆
 * 同时将消息持久化到 model_chat_message 表，供历史查询使用
 */
@Slf4j
@Service
public class ModelChatServiceImpl implements IModelChatService {

    private final IModelConfigService modelConfigService;
    private final ModelChatSessionMapper sessionMapper;
    private final ModelChatMessageMapper messageMapper;
    private final ChatMemoryRepository memoryRepository;

    /**
     * 缓存每个模型对应的 ChatClient（避免重复构建）
     * key: modelId
     */
    private final Map<Long, ChatClient> chatClientCache = new ConcurrentHashMap<>();

    public ModelChatServiceImpl(IModelConfigService modelConfigService,
                                ModelChatSessionMapper sessionMapper,
                                ModelChatMessageMapper messageMapper,
                                ChatMemoryRepository memoryRepository) {
        this.modelConfigService = modelConfigService;
        this.sessionMapper = sessionMapper;
        this.messageMapper = messageMapper;
        this.memoryRepository = memoryRepository;
        log.info("ModelChatServiceImpl 初始化，使用 ChatMemoryRepository 类型：{}",
                memoryRepository.getClass().getSimpleName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> sendMessage(ChatSendDTO dto) {
        String currentUser = AuthInfoUtil.getNickName();

        // 1. 获取或创建会话
        ModelChatSession session = getOrCreateSession(dto, currentUser);
        String sessionId = session.getSessionId();

        // 2. 获取模型配置
        ModelConfig modelConfig = getModelConfig(dto.getModelId(), session.getModelId());
        if (modelConfig == null || modelConfig.getStatus() == 0) {
            throw new ParamErrorException("未找到可用的LLM模型，请先在「模型配置」中添加并启用一个LLM类型的模型");
        }

        // 3. 持久化用户消息
        saveMessage(sessionId, "user", dto.getMessage());

        // 4. 构建带记忆的 ChatClient 并发送
        ChatClient chatClient = buildChatClient(modelConfig);

        String reply;
        try {
            reply = chatClient.prompt()
                    .user(dto.getMessage())
                    .advisors(advisor -> advisor.param(
                            ChatMemory.CONVERSATION_ID, sessionId))
                    .call()
                    .content();
        } catch (Exception e) {
            log.error("调用模型失败，sessionId={}, modelId={}", sessionId, modelConfig.getId(), e);
            throw new RuntimeException("模型调用失败：" + e.getMessage(), e);
        }

        // 5. 持久化 assistant 回复
        saveMessage(sessionId, "assistant", reply);

        // 6. 更新会话名称（第一条消息截取前20字作为名称）
        if (StrUtil.isBlank(session.getSessionName())) {
            String name = StrUtil.sub(dto.getMessage(), 0, 20);
            session.setSessionName(name);
            sessionMapper.updateById(session);
        }

        return Map.of("reply", reply, "sessionId", sessionId);
    }

    @Override
    public SseEmitter sendMessageStream(ChatSendDTO dto) {
        String currentUser = AuthInfoUtil.getNickName();

        // 1. 获取或创建会话
        ModelChatSession session = getOrCreateSession(dto, currentUser);
        String sessionId = session.getSessionId();

        // 2. 获取模型配置
        ModelConfig modelConfig = getModelConfig(dto.getModelId(), session.getModelId());
        if (modelConfig == null || modelConfig.getStatus() == 0) {
            throw new ParamErrorException("未找到可用的LLM模型，请先在「模型配置」中添加并启用一个LLM类型的模型");
        }

        // 3. 持久化用户消息（流式开始前先入库，方便前端立即展示）
        saveMessage(sessionId, "user", dto.getMessage());

        // 4. 构建带记忆的 ChatClient
        ChatClient chatClient = buildChatClient(modelConfig);

        // 5. 创建 SseEmitter（5分钟超时）
        SseEmitter emitter = new SseEmitter(300_000L);

        // 6. 用于收集完整回复
        StringBuffer fullReply = new StringBuffer();

        // 7. 流式调用模型
        chatClient.prompt()
                .user(dto.getMessage())
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, sessionId))
                .stream()
                .content()
                .subscribe(
                        token -> {
                            // 每个 token 发送一条 SSE 事件
                            try {
                                emitter.send(SseEmitter.event().data(token));
                                fullReply.append(token);
                            } catch (Exception e) {
                                // 客户端断开连接时 emit 会失败，取消订阅即可
                                log.debug("SSE 发送失败（客户端可能已断开），sessionId={}", sessionId);
                            }
                        },
                        error -> {
                            // 模型调用出错
                            log.error("流式调用模型失败，sessionId={}", sessionId, error);
                            emitter.completeWithError(error);
                        },
                        () -> {
                            // 流结束，持久化 assistant 消息
                            try {
                                saveMessage(sessionId, "assistant", fullReply.toString());

                                // 更新会话名称
                                if (StrUtil.isBlank(session.getSessionName())) {
                                    String name = StrUtil.sub(dto.getMessage(), 0, 20);
                                    session.setSessionName(name);
                                    sessionMapper.updateById(session);
                                }

                                // 发送结束事件（带上 sessionId 方便前端关联）
                                emitter.send(SseEmitter.event()
                                        .name("done")
                                        .data(Map.of("sessionId", sessionId)));
                                emitter.complete();
                            } catch (Exception e) {
                                log.error("SSE 结束处理失败，sessionId={}", sessionId, e);
                                emitter.completeWithError(e);
                            }
                        }
                );

        return emitter;
    }

    @Override
    public List<ModelChatSession> listSessionsByCurrentUser() {
        String currentUser = AuthInfoUtil.getNickName();
        return sessionMapper.selectList(new LambdaQueryWrapper<ModelChatSession>()
                .eq(ModelChatSession::getCreateBy, currentUser)
                .orderByDesc(ModelChatSession::getUpdateTime));
    }

    @Override
    public List<ModelChatMessage> listMessages(String sessionId) {
        return messageMapper.selectBySessionId(sessionId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteSession(String sessionId) {
        // 删除会话
        sessionMapper.delete(new LambdaQueryWrapper<ModelChatSession>()
                .eq(ModelChatSession::getSessionId, sessionId));
        // 删除消息
        messageMapper.delete(new LambdaQueryWrapper<ModelChatMessage>()
                .eq(ModelChatMessage::getSessionId, sessionId));
        // 清除 Spring AI 持久化记忆（按 conversationId 删除）
        memoryRepository.deleteByConversationId(sessionId);
        return true;
    }

    // ----------------------------------------------------------------
    // 私有方法
    // ----------------------------------------------------------------

    /**
     * 获取或创建会话
     */
    private ModelChatSession getOrCreateSession(ChatSendDTO dto, String currentUser) {
        if (StrUtil.isNotBlank(dto.getSessionId())) {
            ModelChatSession session = sessionMapper.selectBySessionId(dto.getSessionId());
            if (session == null) {
                throw new ParamErrorException("会话不存在：" + dto.getSessionId());
            }
            return session;
        }

        // 确定模型
        Long modelId = dto.getModelId();
        if (modelId == null) {
            ModelConfig defaultModel = modelConfigService.getDefaultModel("LLM");
            if (defaultModel == null) {
                throw new ParamErrorException("未找到默认LLM模型，请先配置");
            }
            modelId = defaultModel.getId();
        }

        // 创建新会话
        ModelChatSession session = new ModelChatSession();
        session.setSessionId(IdUtil.fastSimpleUUID())
                .setModelId(modelId)
                .setCreateBy(currentUser)
                .setCreateTime(new Date());
        sessionMapper.insert(session);
        return session;
    }

    /**
     * 获取模型配置
     */
    private ModelConfig getModelConfig(Long requestModelId, Long sessionModelId) {
        Long modelId = requestModelId != null ? requestModelId : sessionModelId;
        if (modelId != null) {
            return modelConfigService.getById(modelId);
        }
        return modelConfigService.getDefaultModel("LLM");
    }

    /**
     * 持久化消息到数据库
     */
    private void saveMessage(String sessionId, String role, String content) {
        ModelChatMessage msg = new ModelChatMessage();
        msg.setSessionId(sessionId)
                .setRole(role)
                .setContent(content)
                .setCreateTime(new Date());
        messageMapper.insert(msg);
    }

    /**
     * 根据模型配置构建带记忆的 ChatClient
     * Spring AI 2.0：使用 MessageWindowChatMemory + MessageChatMemoryAdvisor 实现窗口记忆
     */
    private ChatClient buildChatClient(ModelConfig modelConfig) {
        return chatClientCache.computeIfAbsent(modelConfig.getId(), id -> {
            log.info("构建 ChatClient，modelId={}, modelCode={}", id, modelConfig.getModelCode());

            // Spring AI 2.0：直接通过 OpenAiChatOptions 配置 baseUrl/apiKey/model
            OpenAiChatOptions chatOptions = OpenAiChatOptions.builder()
                    .baseUrl(modelConfig.getBaseUrl())
                    .apiKey(StrUtil.blankToDefault(modelConfig.getApiKey(), "none"))
                    .model(modelConfig.getModelCode())
                    .temperature(modelConfig.getTemperature() != null
                            ? modelConfig.getTemperature().doubleValue() : 0.7)
                    .maxTokens(modelConfig.getMaxTokens() != null
                            ? modelConfig.getMaxTokens() : 8192)
                    .build();

            OpenAiChatModel chatModel = OpenAiChatModel.builder()
                    .options(chatOptions)
                    .build();

            // Spring AI 2.0 记忆：MessageWindowChatMemory，窗口20条，使用 Spring 注入的 ChatMemoryRepository（实际为 JdbcChatMemoryRepository，持久化到 MySQL）
            MessageWindowChatMemory chatMemory = MessageWindowChatMemory.builder()
                    .chatMemoryRepository(memoryRepository)
                    .maxMessages(20)
                    .build();

            return ChatClient.builder(chatModel)
                    .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                    .build();
        });
    }

    /**
     * 当模型配置变更时，清除对应缓存，下次调用会重建 ChatClient
     */
    public void invalidateChatClient(Long modelId) {
        chatClientCache.remove(modelId);
        log.info("已清除模型 {} 的 ChatClient 缓存", modelId);
    }
}
