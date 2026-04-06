package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.entity.ApiMetric;
import org.apache.ibatis.annotations.Mapper;

/**
 * 数据查询指标Mapper接口
 *
 * @author system
 * @since 2025-12-16
 */
@Mapper
public interface ApiMetricMapper extends BaseMapper<ApiMetric> {

}