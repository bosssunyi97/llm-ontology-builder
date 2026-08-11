package com.cmict.model.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.frame.mybatisplus.model.PageParam;
import com.cmict.model.entity.ModelConfig;
import com.cmict.model.mapper.ModelConfigMapper;
import com.cmict.model.model.ao.ModelConfigQueryParam;
import com.cmict.model.model.dto.ModelConfigSaveDTO;
import com.cmict.model.service.IModelChatService;
import com.cmict.model.service.IModelConfigService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Date;

/**
 * 模型配置 Service 实现
 */
@Slf4j
@Service
public class ModelConfigServiceImpl extends ServiceImpl<ModelConfigMapper, ModelConfig>
        implements IModelConfigService {

    @Autowired
    private org.springframework.context.ApplicationContext applicationContext;

    @Override
    public Page<ModelConfig> pageList(PageParam pageParam, ModelConfigQueryParam param) {
        Page<ModelConfig> page = new Page<>(pageParam.getCurrentPage(), pageParam.getPageSize());
        LambdaQueryWrapper<ModelConfig> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(param.getModelName()), ModelConfig::getModelName, param.getModelName())
                .eq(StrUtil.isNotBlank(param.getModelType()), ModelConfig::getModelType, param.getModelType())
                .eq(param.getStatus() != null, ModelConfig::getStatus, param.getStatus())
                .orderByDesc(ModelConfig::getCreateTime);
        return page(page, wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addModel(ModelConfigSaveDTO dto) {
        // 名称唯一校验
        long count = count(new LambdaQueryWrapper<ModelConfig>()
                .eq(ModelConfig::getModelName, dto.getModelName()));
        if (count > 0) {
            throw new ParamErrorException("模型名称已存在：" + dto.getModelName());
        }

        // 如果设为默认，先取消同类型旧默认
        if (Integer.valueOf(1).equals(dto.getIsDefault())) {
            clearDefault(dto.getModelType(), null);
        }

        ModelConfig entity = buildEntity(dto, new ModelConfig());
        entity.setCreateBy(AuthInfoUtil.getNickName())
                .setCreateTime(new Date());
        return save(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateModel(ModelConfigSaveDTO dto) {
        if (dto.getId() == null) {
            throw new ParamErrorException("更新时ID不能为空");
        }
        ModelConfig exist = getByIdRequired(dto.getId());

        // 名称唯一校验（排除自身）
        long count = count(new LambdaQueryWrapper<ModelConfig>()
                .eq(ModelConfig::getModelName, dto.getModelName())
                .ne(ModelConfig::getId, dto.getId()));
        if (count > 0) {
            throw new ParamErrorException("模型名称已存在：" + dto.getModelName());
        }

        // 如果设为默认，先取消同类型旧默认
        if (Integer.valueOf(1).equals(dto.getIsDefault())) {
            clearDefault(dto.getModelType(), dto.getId());
        }

        buildEntity(dto, exist)
                .setUpdateBy(AuthInfoUtil.getNickName())
                .setUpdateTime(new Date());
        boolean ok = updateById(exist);
        // 配置变更后清掉对应 ChatClient 缓存（保证下次用新 baseUrl/apiKey 等）
        if (ok) {
            invalidateChatClientSafely(exist.getId());
        }
        return ok;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteModel(Long id) {
        boolean ok = removeById(id);
        if (ok) {
            invalidateChatClientSafely(id);
        }
        return ok;
    }

    /**
     * 通过 ApplicationContext 延迟获取 ChatService，避免循环依赖
     */
    private void invalidateChatClientSafely(Long modelId) {
        try {
            IModelChatService chatService = applicationContext.getBean(IModelChatService.class);
            chatService.invalidateChatClient(modelId);
        } catch (Exception e) {
            log.warn("清理ChatClient缓存失败，modelId={}，原因：{}", modelId, e.getMessage());
        }
    }

    @Override
    public ModelConfig getDefaultModel(String modelType) {
        return baseMapper.selectDefaultByType(modelType);
    }

    @Override
    public ModelConfig getByIdRequired(Long id) {
        ModelConfig config = getById(id);
        if (config == null) {
            throw new ParamErrorException("模型不存在，id=" + id);
        }
        return config;
    }

    // ----------------------------------------------------------------
    // 私有方法
    // ----------------------------------------------------------------

    /**
     * 取消同类型的旧默认（排除 excludeId）
     */
    private void clearDefault(String modelType, Long excludeId) {
        LambdaQueryWrapper<ModelConfig> wrapper = new LambdaQueryWrapper<ModelConfig>()
                .eq(ModelConfig::getModelType, modelType)
                .eq(ModelConfig::getIsDefault, 1);
        if (excludeId != null) {
            wrapper.ne(ModelConfig::getId, excludeId);
        }
        ModelConfig clearEntity = new ModelConfig();
        clearEntity.setIsDefault(0);
        update(clearEntity, wrapper);
    }

    private ModelConfig buildEntity(ModelConfigSaveDTO dto, ModelConfig entity) {
        entity.setModelName(dto.getModelName())
                .setModelType(dto.getModelType())
                .setModelCode(dto.getModelCode())
                .setProvider(dto.getProvider())
                .setBaseUrl(dto.getBaseUrl())
                .setApiKey(dto.getApiKey())
                .setApiVersion(dto.getApiVersion())
                .setMaxTokens(dto.getMaxTokens() != null ? dto.getMaxTokens() : 8192)
                .setTemperature(dto.getTemperature() != null ? dto.getTemperature() : new BigDecimal("0.70"))
                .setIsDefault(dto.getIsDefault())
                .setStatus(dto.getStatus())
                .setRemark(dto.getRemark());
        return entity;
    }
}
