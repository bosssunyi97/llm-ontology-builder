package com.cmict.dbapi.service.impl;

import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ReflectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.constant.DbApiConst;
import com.cmict.dbapi.mapper.CommonMapper;
import com.cmict.dbapi.service.ISqlExecutingService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.builder.SqlSourceBuilder;
import org.apache.ibatis.mapping.SqlSource;
import org.apache.ibatis.parsing.XNode;
import org.apache.ibatis.parsing.XPathParser;
import org.apache.ibatis.scripting.xmltags.DynamicContext;
import org.apache.ibatis.scripting.xmltags.DynamicSqlSource;
import org.apache.ibatis.scripting.xmltags.SqlNode;
import org.apache.ibatis.scripting.xmltags.XMLScriptBuilder;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Slf4j
@Service
public class SqlExecutingServiceImpl implements ISqlExecutingService {

    private Configuration mybatisConfiguration;
    @Resource(name = "dbapiCommonMapper")
    private CommonMapper commonMapper;


    // 从 SqlSessionFactory 中提取 MybatisConfiguration
    @Autowired
    public void setSqlSessionFactory(SqlSessionFactory sqlSessionFactory) {
        // 兼容：若依默认使用 MyBatis Configuration（非 MyBatis-Plus 的 MybatisConfiguration）
        this.mybatisConfiguration = sqlSessionFactory.getConfiguration();
    }

    @DS("#dynamic.ds")
    @Override
    public Object getObject(String ds, String sql, Map param, boolean scripted) {
        String executedSql = scripted ? parseSqlScript(sql, param, false) : sql;
        return commonMapper.getObject(executedSql, param);
    }

    @DS("#dynamic.ds")
    @Override
    public Map<String, Object> queryMap(String ds, String sql, Map param, boolean scripted) {
        String executedSql = scripted ? parseSqlScript(sql, param, false) : sql;
        return commonMapper.queryMap(executedSql, param);
    }

    @DS("#dynamic.ds")
    @Override
    public List<Object> listObjects(String ds, String sql, Map param, boolean scripted) {
        String executedSql = scripted ? parseSqlScript(sql, param, false) : sql;
        return commonMapper.listObjects(executedSql, param);
    }

    @DS("#dynamic.ds")
    @Override
    public List<Map<String, Object>> queryList(String ds, String sql, Map param, boolean scripted) {
        String executedSql = scripted ? parseSqlScript(sql, param, false) : sql;
        return commonMapper.queryList(executedSql, param);
    }

    @DS("#dynamic.ds")
    @Override
    public Page<Map<String, Object>> queryPage(String ds, String sql, String countSql, Map param, boolean scripted) {
        Page<Map<String, Object>> page = new Page<>();
        Object current = param.get(DbApiConst.CURRENT_PAGE_FIELD);
        if (current != null && NumberUtil.isLong(current.toString())) {
            long currentPage = Long.parseLong(current.toString());
            if (currentPage > 0) {
                page.setCurrent(currentPage);
            }
        }
        Object size = param.get(DbApiConst.PAGE_SIZE_FIELD);
        if (size != null && NumberUtil.isLong(size.toString())) {
            long pageSize = Long.parseLong(size.toString());
            if (pageSize > 0 && pageSize <= DbApiConst.MAX_PAGE_SIZE) {
                page.setSize(pageSize);
            }
        }
        String executedSql = scripted ? parseSqlScript(sql, param, false) : sql;
        if (StrUtil.isNotBlank(countSql)) {
            String executedCountSql = scripted ? parseSqlScript(countSql, param, false) : countSql;
            long offset = page.getSize() * (page.getCurrent() - 1);
            Long count = commonMapper.getCount(executedCountSql, param);
            if (count != null && count > 0) {
                page = new Page<>(page.getCurrent(), page.getSize(), count);
            }
            List<Map<String, Object>> list = commonMapper.listByPage(executedSql, param, offset, page.getSize());
            page.setRecords(list);
            return page;
        } else {
            return commonMapper.queryPage(page, executedSql, param);
        }
    }

    @Override
    public String parseSqlScript(String oriSql, Map param, boolean thrown) {
        try {
            String script = "<script>\n" + oriSql + "\n</script>";
            XPathParser parser = new XPathParser(script);
            XNode xNode = parser.evalNode("/script");
            XMLScriptBuilder builder = new XMLScriptBuilder(mybatisConfiguration, xNode, Map.class);
            SqlSource sqlSource = builder.parseScriptNode();
            DynamicSqlSource dynamicSqlSource = (DynamicSqlSource) sqlSource;
            Map<String, Map> paramObj = MapUtil.newHashMap();
            paramObj.put("param", param);
            DynamicContext context = new DynamicContext(mybatisConfiguration, paramObj);
            ((SqlNode) ReflectUtil.getFieldValue(dynamicSqlSource, "rootSqlNode")).apply(context);
            return context.getSql();
        } catch (Exception e) {
            if (thrown) {
                throw e;
            } else {
                log.error("解析sql script脚本异常", e);
                return oriSql;
            }
        }
    }

    @Override
    public String parseSqlParam(String oriSql, Map param) {
        SqlSourceBuilder builder = new SqlSourceBuilder(mybatisConfiguration);
        Map<String, Object> paramObj = MapUtil.newHashMap();
        paramObj.put("param", param);
        SqlSource sqlSource = builder.parse(oriSql, Map.class, paramObj);
        return sqlSource.getBoundSql(param).getSql();
    }
}
