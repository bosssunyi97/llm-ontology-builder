package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.List;
import java.util.Map;

/**
 * sql执行 服务类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
public interface ISqlExecutingService {

    /**
     * Object查询
     *
     * @param ds
     * @param sql
     * @param param
     * @param scripted
     * @return
     */
    Object getObject(String ds, String sql, Map param, boolean scripted);

    /**
     * Map查询
     *
     * @param ds
     * @param sql
     * @param param
     * @param scripted
     * @return
     */
    Map<String, Object> queryMap(String ds, String sql, Map param, boolean scripted);

    /**
     * List-Object查询
     *
     * @param ds
     * @param sql
     * @param param
     * @param scripted
     * @return
     */
    List<Object> listObjects(String ds, String sql, Map param, boolean scripted);

    /**
     * List-Map查询
     *
     * @param ds
     * @param sql
     * @param param
     * @param scripted
     * @return
     */
    List<Map<String, Object>> queryList(String ds, String sql, Map param, boolean scripted);

    /**
     * 分页查询
     *
     * @param ds
     * @param sql
     * @param countSql
     * @param param
     * @param scripted
     * @return
     */
    Page<Map<String, Object>> queryPage(String ds, String sql, String countSql, Map param, boolean scripted);

    /**
     * 解析sql script脚本
     *
     * @param oriSql
     * @param param
     * @param thrown
     * @return
     */
    String parseSqlScript(String oriSql, Map param, boolean thrown);

    /**
     * 解析sql参数
     *
     * @param oriSql
     * @param param
     * @return
     */
    String parseSqlParam(String oriSql, Map param);

}
