package com.cmict.dbapi.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.frame.mybatisplus.annotation.scope.TenantScope;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 通用mapper
 *
 * @author wangzh
 * @version 2023/8/23
 * @since 2023/8/23
 */
@Mapper
@TenantScope(ignore = true)
public interface CommonMapper {

    /**
     * Object查询
     *
     * @param sql
     * @param param
     * @return
     */
    @Select({"${sql}"})
    @TenantScope(ignore = true)
    Object getObject(@Param("sql") String sql, @Param("param") Map param);

    /**
     * Map查询
     *
     * @param sql
     * @param param
     * @return
     */
    @Select({"${sql}"})
    @TenantScope(ignore = true)
    Map<String, Object> queryMap(@Param("sql") String sql, @Param("param") Map param);

    /**
     * Object集合查询
     *
     * @param sql
     * @param param
     * @return
     */
    @Select({"${sql}"})
    @TenantScope(ignore = true)
    List<Object> listObjects(@Param("sql") String sql, @Param("param") Map param);

    /**
     * List查询
     *
     * @param sql
     * @param param
     * @return
     */
    @Select({"${sql}"})
    @TenantScope(ignore = true)
    List<Map<String, Object>> queryList(@Param("sql") String sql, @Param("param") Map param);

    /**
     * 分页查询
     *
     * @param page
     * @param sql
     * @param param
     * @return
     */
    @Select({"${sql}"})
    @TenantScope(ignore = true)
    Page<Map<String, Object>> queryPage(Page page, @Param("sql") String sql, @Param("param") Map param);

    /**
     * 计数查询
     *
     * @param sql
     * @param param
     * @return
     */
    @Select({"${sql}"})
    @TenantScope(ignore = true)
    Long getCount(@Param("sql") String sql, @Param("param") Map param);

    /**
     * 获取分页查询列表
     *
     * @param sql
     * @param param
     * @param offset
     * @param size
     * @return
     */
    @Select({"${sql} limit #{offset}, #{size}"})
    @TenantScope(ignore = true)
    List<Map<String, Object>> listByPage(@Param("sql") String sql, @Param("param") Map param,
                                         @Param("offset") Long offset, @Param("size") Long size);

}
