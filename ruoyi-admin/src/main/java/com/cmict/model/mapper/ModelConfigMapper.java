package com.cmict.model.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.model.entity.ModelConfig;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 模型配置 Mapper
 */
@Mapper
public interface ModelConfigMapper extends BaseMapper<ModelConfig> {

    /**
     * 查询指定类型的默认模型
     */
    @Select("SELECT * FROM model_config WHERE model_type = #{modelType} AND is_default = 1 AND status = 1 LIMIT 1")
    ModelConfig selectDefaultByType(@Param("modelType") String modelType);
}
