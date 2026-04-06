package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.entity.ServiceLog;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ServiceLogMapper extends BaseMapper<ServiceLog> {
    // 自定义查询方法可以在这里添加
}