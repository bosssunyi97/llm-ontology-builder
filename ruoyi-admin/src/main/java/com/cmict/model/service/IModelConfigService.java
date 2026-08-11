package com.cmict.model.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.IService;
import com.cmict.frame.mybatisplus.model.PageParam;
import com.cmict.model.entity.ModelConfig;
import com.cmict.model.model.ao.ModelConfigQueryParam;
import com.cmict.model.model.dto.ModelConfigSaveDTO;

/**
 * 模型配置 Service
 */
public interface IModelConfigService extends IService<ModelConfig> {

    /**
     * 分页查询模型配置
     */
    Page<ModelConfig> pageList(PageParam pageParam, ModelConfigQueryParam param);

    /**
     * 新增模型配置
     */
    boolean addModel(ModelConfigSaveDTO dto);

    /**
     * 更新模型配置
     */
    boolean updateModel(ModelConfigSaveDTO dto);

    /**
     * 删除模型配置
     */
    boolean deleteModel(Long id);

    /**
     * 获取指定类型的默认模型
     */
    ModelConfig getDefaultModel(String modelType);

    /**
     * 按ID获取模型，不存在则抛异常
     */
    ModelConfig getByIdRequired(Long id);
}
