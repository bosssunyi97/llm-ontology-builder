package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.entity.DataSourceObject;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 数据源对象 Mapper
 */
@Mapper
public interface DataSourceObjectMapper extends BaseMapper<DataSourceObject> {

    @Select("SELECT * FROM t_data_source_object WHERE ds_id = #{dsId}")
    List<DataSourceObject> selectAllByDsId(@Param("dsId") String dsId);

    @Delete("DELETE FROM t_data_source_object WHERE ds_id = #{dsId}")
    int deleteByDsId(@Param("dsId") String dsId);
}
