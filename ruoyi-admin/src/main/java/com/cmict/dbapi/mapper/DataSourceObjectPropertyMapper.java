package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.entity.DataSourceObjectProperty;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 数据源对象属性 Mapper
 */
@Mapper
public interface DataSourceObjectPropertyMapper extends BaseMapper<DataSourceObjectProperty> {

    @Select("SELECT * FROM t_data_source_object_property WHERE ds_id = #{dsId}")
    List<DataSourceObjectProperty> selectAllByDsId(@Param("dsId") String dsId);

    @Delete("DELETE FROM t_data_source_object_property WHERE ds_id = #{dsId}")
    int deleteByDsId(@Param("dsId") String dsId);
}
