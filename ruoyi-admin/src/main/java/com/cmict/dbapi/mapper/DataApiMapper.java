package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.model.vo.ApiCountVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Mapper
public interface DataApiMapper extends BaseMapper<DataApi> {

    /**
     * 接口计数
     *
     * @param moduleIds
     * @return
     */
    @Select({
            "<script>",
            "select count(1) as apiCount, module_id, disabled from t_data_api",
            "where deleted = 0 and module_id in",
            "<foreach collection = 'moduleIds' index = 'index' item = 'item' open='(' close=')' separator = ','>",
            "#{item}",
            "</foreach>",
            "group by module_id, disabled",
            "</script>"
    })
    List<ApiCountVO> countApi(@Param("moduleIds") List<String> moduleIds);

}
