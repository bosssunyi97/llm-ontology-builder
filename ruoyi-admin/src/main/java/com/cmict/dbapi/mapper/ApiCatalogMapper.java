package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.cmict.dbapi.entity.ApiCatalog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Mapper
public interface ApiCatalogMapper extends BaseMapper<ApiCatalog> {

    @Select({
            "<script>",
            "SELECT COALESCE(MAX(sort), 0)",
            "FROM t_api_catalog",
            "WHERE parent_id = #{parentId}",
            "  AND deleted = 0",
            "</script>"
    })
    int getMaxCatalogSortOfParent(@Param("parentId") Long parentId);
}
