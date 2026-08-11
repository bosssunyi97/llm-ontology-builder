package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.dynamic.datasource.DynamicRoutingDataSource;
import com.alibaba.druid.pool.DruidDataSource;
import com.baomidou.dynamic.datasource.creator.DataSourceCreator;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DbApiCache;
import com.cmict.dbapi.constant.DbTypeEnum;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.mapper.DataSourceMapper;
import com.cmict.dbapi.model.ao.DataSourceParam;
import com.cmict.dbapi.model.dto.DataSourceAddDTO;
import com.cmict.dbapi.model.dto.DataSourceConnectDto;
import com.cmict.dbapi.model.dto.DataSourceTestDTO;
import com.cmict.dbapi.model.dto.DataSourceUpdateDTO;
import com.cmict.dbapi.model.vo.DataSourceBaseVO;
import com.cmict.dbapi.model.vo.DataSourceDetails;
import com.cmict.dbapi.model.vo.DataSourceInfo;
import com.cmict.dbapi.model.vo.DataSourcePageVO;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.core.model.EnumItem;
import com.cmict.frame.core.util.cipher.Sm4Util;
import com.cmict.frame.mybatisplus.model.PageParam;
import com.cmict.frame.redis.annotation.RedisCacheEvict;
import com.cmict.frame.redis.annotation.RedisCached;
import com.cmict.frame.redis.util.RedisUtil;
import com.cmict.system.mapper.SysUserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @author wangzh
 * @version 2023/8/17
 * @since 2023/8/17
 */
@Slf4j
@Service
public class DataSourceServiceImpl extends ServiceImpl<DataSourceMapper, DataSource>
        implements IDataSourceService {


    private final javax.sql.DataSource dataSource;

    /**
     * dbapi 专用 DynamicRoutingDataSource（优先使用）。
     */
    private final DynamicRoutingDataSource dbapiRoutingDataSource;

    /**
     * dynamic-datasource 的 DataSourceCreator（可能不存在：例如排除了自动配置）。
     */
    private final DataSourceCreator dataSourceCreator;

    private List<String> defaultDsNames;

    public DataSourceServiceImpl(javax.sql.DataSource ds,
                                 @Qualifier("dbapiRoutingDataSource") ObjectProvider<DynamicRoutingDataSource> dbapiDsProvider,
                                 ObjectProvider<DataSourceCreator> dsCreatorProvider) {
        this.dataSource = ds;
        this.dbapiRoutingDataSource = dbapiDsProvider != null ? dbapiDsProvider.getIfAvailable() : null;
        this.dataSourceCreator = dsCreatorProvider != null ? dsCreatorProvider.getIfAvailable() : null;

        DynamicRoutingDataSource routingDataSource = resolveRoutingDataSource();
        if (routingDataSource != null) {
            this.defaultDsNames = CollUtil.newArrayList(routingDataSource.getDataSources().keySet());
            log.info("加载默认数据源：{}", this.defaultDsNames);
        } else {
            this.defaultDsNames = CollUtil.newArrayList();
            log.warn("未获取到 DynamicRoutingDataSource，当前主 DataSource 类型为 {}，dbapi 动态数据源能力将降级", this.dataSource.getClass().getName());
        }
    }

    private DynamicRoutingDataSource resolveRoutingDataSource() {
        if (this.dbapiRoutingDataSource != null) {
            return this.dbapiRoutingDataSource;
        }
        if (this.dataSource instanceof DynamicRoutingDataSource dynamicRoutingDataSource) {
            return dynamicRoutingDataSource;
        }
        return null;
    }

    private javax.sql.DataSource buildDruidDataSource(DataSourceProperty property) {
        DruidDataSource druid = new DruidDataSource();
        druid.setName(property.getPoolName());
        druid.setDriverClassName(property.getDriverClassName());
        druid.setUrl(property.getUrl());
        druid.setUsername(property.getUsername());
        druid.setPassword(property.getPassword());
        druid.setInitialSize(1);
        druid.setMinIdle(1);
        druid.setMaxActive(8);
        druid.setMaxWait(30000);
        druid.setValidationQuery("SELECT 1");
        druid.setTestWhileIdle(true);
        druid.setTestOnBorrow(false);
        druid.setTestOnReturn(false);
        return druid;
    }

    @Autowired
    private RedisUtil redisUtil;

    @Override
    public List<String> getDefaultDsNames() {
        return this.defaultDsNames;
    }

    @Override
    public List<String> getCurrentDsNames() {
        DynamicRoutingDataSource routingDataSource = resolveRoutingDataSource();
        if (routingDataSource != null) {
            return CollUtil.newArrayList(routingDataSource.getDataSources().keySet());
        }
        return CollUtil.newArrayList();
    }

    @Override
    public void addCurrentDs(DataSourceInfo dsInfo) {
        DynamicRoutingDataSource routingDataSource = resolveRoutingDataSource();
        if (routingDataSource == null) {
            log.warn("未获取到 DynamicRoutingDataSource，跳过 addCurrentDs({})", dsInfo != null ? dsInfo.getId() : null);
            return;
        }
        DataSourceProperty property = new DataSourceProperty();
        property.setPoolName(dsInfo.getId());
        property.setDriverClassName(dsInfo.getDriverClass());
        property.setUrl(dsInfo.getJdbcUrl());
        property.setUsername(dsInfo.getUsername());
        property.setPassword(dsInfo.getPassword());

        javax.sql.DataSource ds;
        if (dataSourceCreator != null && dataSourceCreator.support(property)) {
            ds = dataSourceCreator.createDataSource(property);
        } else {
            ds = buildDruidDataSource(property);
            log.warn("未找到可用 DataSourceCreator，已使用 DruidDataSource 兜底创建数据源({})", dsInfo != null ? dsInfo.getId() : null);
        }
        routingDataSource.addDataSource(dsInfo.getId(), ds);
    }

    @Override
    public void removeInvalidDs() {
        DynamicRoutingDataSource routingDataSource = resolveRoutingDataSource();
        if (routingDataSource == null) {
            return;
        }
        List<String> currentDsList = getCurrentDsNames();
        List<String> cacheList = redisUtil.scan(DbApiCache.DS);
        List<String> dsCaches = new ArrayList<>();
        if (CollUtil.isNotEmpty(cacheList)) {
            cacheList.forEach(cache -> dsCaches.add(cache.replace(DbApiCache.DS, "")));
        }
        for (String ds : currentDsList) {
            if (!defaultDsNames.contains(ds) && !dsCaches.contains(ds)) {
                try {
                    routingDataSource.removeDataSource(ds);
                    log.info("移除无效数据源{}", ds);
                } catch (Exception e) {
                    log.error("移除无效数据源{}失败", ds, e);
                }
            }
        }
    }

    @Override
    public List<EnumItem<String, String>> listDbTypes() {
        List<EnumItem<String, String>> list = new ArrayList<>();
        for (DbTypeEnum e : DbTypeEnum.values()) {
            list.add(new EnumItem<>(e.getType(), e.getType()));
        }
        return list;
    }

    @Override
    public List<DataSourceBaseVO> listDataSource(DataSourceParam param) {
        LambdaQueryWrapper<DataSource> wrapper = createWrapper(param);
        wrapper.orderByAsc(DataSource::getDsName);
        List<DataSource> datasourceList = list(wrapper);
        return BeanUtil.copyToList(datasourceList, DataSourceBaseVO.class);
    }

    @Autowired
    private DataSourceMapper dataSourceMapper;

    @Override
    public Page<DataSourcePageVO> pageDataSource(PageParam cond, DataSourceParam param) {
        Page<DataSource> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        LambdaQueryWrapper<DataSource> wrapper = createWrapper(param);
        wrapper.orderBy(true, ObjectUtil.equal(1, cond.getAscFlag()), DataSource::getCreateTime);
        dataSourceMapper.selectPage(page, wrapper);
        Page<DataSourcePageVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isNotEmpty(page.getRecords())) {
            result.setRecords(BeanUtil.copyToList(page.getRecords(), DataSourcePageVO.class));
        }
        return result;
    }

    @Override
    public DataSourceDetails getDataSourceDetails(String id, Integer encrypt) throws Exception {
        DataSource ds = getById(id);
        if (ds == null) {
            throw new ParamErrorException("数据源不存在");
        }
        DataSourceDetails details = BeanUtil.copyProperties(ds, DataSourceDetails.class);
        try {
            details.setUsername(Sm4Util.decode(details.getUsername()))
                    .setPassword(Sm4Util.decode(details.getPassword()));
        } catch (Exception e) {
            log.error("数据源用户名或密码解密失败", e);
            throw new RuntimeException("数据源用户名或密码解密失败");
        }
     /*   try {
            details.setUsername(Sm4Util.encode(details.getUsername(), Sm4Util.LOGIN_KEY, encrypt))
                    .setPassword(Sm4Util.encode(details.getPassword(), Sm4Util.LOGIN_KEY, encrypt));
        } catch (Exception e) {
            log.error("数据源用户名或密码传输加密失败", e);
            throw new RuntimeException("数据源用户名或密码传输加密失败");
        }*/
        return details;
    }

    @RedisCached(name = DbApiCache.DS, key = "#id", unless = "#result == null", expires = 24, timeUnit = TimeUnit.HOURS)
    @Override
    public DataSourceInfo getDataSourceCache(String id) {
        try {
            DataSourceDetails details = getDataSourceDetails(id, 0);
            return BeanUtil.copyProperties(details, DataSourceInfo.class);
        } catch (Exception e) {
            log.error("查询数据源失败", e);
            return null;
        }
    }

    @Override
    public boolean addDataSource(DataSourceAddDTO dto) throws Exception {
        dto.setDbType(dto.getDbType());
        checkDsName(dto.getDsName());
        DataSource ds = BeanUtil.copyProperties(dto, DataSource.class);
        ds.createDefaultInfo();
        reEncodeParams(ds, dto.getEncrypt());
        return save(ds);
    }

    @RedisCacheEvict(name = DbApiCache.DS, key = "#dto.id")
    @Override
    public boolean updateDataSource(DataSourceUpdateDTO dto) throws Exception {
        DataSource ds = getById(dto.getId());
        if (ds == null) {
            throw new ParamErrorException("数据源不存在");
        }
        dto.setDbType(dto.getDbType());
        if (!StrUtil.equalsIgnoreCase(dto.getDsName(), ds.getDsName())) {
            checkDsName(dto.getDsName());
        }
        DataSource param = BeanUtil.copyProperties(dto, DataSource.class);
        reEncodeParams(param, dto.getEncrypt());
        return updateById(param);
    }

    @RedisCacheEvict(name = DbApiCache.DS, key = "#idList", batch = true)
    @Override
    public boolean disableDataSource(List<String> idList, Integer disabled) {
        List<DataSource> params = new ArrayList<>();
        idList.forEach(id -> params.add(new DataSource().setId(id).setDisabled(disabled)));
        return updateBatchById(params);
    }

    @RedisCacheEvict(name = DbApiCache.DS, key = "#idList", batch = true)
    @Override
    public boolean deleteDataSource(List<String> idList) {
        return removeBatchByIds(idList);
    }

    @Override
    public boolean testDataSource(DataSourceTestDTO dto) throws Exception {
        try {
            dto.setUsername(Sm4Util.decode(dto.getUsername(), Sm4Util.LOGIN_KEY))
                    .setPassword(Sm4Util.decode(dto.getPassword(), Sm4Util.LOGIN_KEY));
        } catch (Exception e) {
            log.error("数据源用户名或密码解密失败", e);
            throw new ParamErrorException("数据源用户名或密码解密失败");
        }

        return testConnection(dto.getDriverClass(), dto.getJdbcUrl(), dto.getUsername(), dto.getPassword());
    }

    private boolean testConnection(String driverClass, String jdbcUrl, String username, String password) {
        try {
            if (StrUtil.isNotBlank(driverClass)) {
                try {
                    Class.forName(driverClass);
                } catch (ClassNotFoundException ignored) {
                    // 交给 DriverManager 自动发现（SPI）
                }
            }
            try (Connection conn = DriverManager.getConnection(jdbcUrl, username, password)) {
                return conn.isValid(3);
            }
        } catch (Exception e) {
            log.error("数据源连接测试失败", e);
            throw new ParamErrorException("数据源测试失败：" + e.getMessage());
        }
    }

    /**
     * 构造查询条件
     *
     * @param param
     * @return
     */
    private LambdaQueryWrapper<DataSource> createWrapper(DataSourceParam param) {
        LambdaQueryWrapper<DataSource> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StrUtil.isNotBlank(param.getDbType()), DataSource::getDbType, param.getDbType())
                .eq(param.getDisabled() != null, DataSource::getDisabled, param.getDisabled())
                .like(StrUtil.isNotBlank(param.getDsName()), DataSource::getDsName, param.getDsName());
        return wrapper;
    }

    /**
     * 解密入参后，再加密存储
     *
     * @param ds
     * @param encrypt
     * @throws Exception
     */
    private void reEncodeParams(DataSource ds, Integer encrypt) throws Exception {
        try {
            ds.setUsername(Sm4Util.decode(ds.getUsername(), Sm4Util.LOGIN_KEY))
                    .setPassword(Sm4Util.decode(ds.getPassword(), Sm4Util.LOGIN_KEY));
        } catch (Exception e) {
            log.error("数据源用户名或密码解密失败", e);
            throw new ParamErrorException("数据源用户名或密码解密失败");
        }
        try {
            ds.setUsername(Sm4Util.encode(ds.getUsername()))
                    .setPassword(Sm4Util.encode(ds.getPassword()));
        } catch (Exception e) {
            log.error("数据源用户名或密码加密失败", e);
            throw new RuntimeException("数据源用户名或密码加密失败");
        }
    }

//    /**
//     * 校验数据库类型
//     *
//     * @param dbType
//     * @throws Exception
//     */
//    private DbTypeEnum checkDbType(String dbType) throws Exception {
//        DbTypeEnum e = DbTypeEnum.getEnum(dbType);
//        if (e == null) {
//            throw new ParamErrorException("暂不支持" + dbType + "数据库");
//        }
//        return e;
//    }

    /**
     * 校验数据源名称唯一性
     *
     * @param dsName
     * @throws Exception
     */
    private void checkDsName(String dsName) throws Exception {
        if (defaultDsNames.contains(dsName)) {
            throw new ParamErrorException("不可命名为默认数据源" + dsName);
        }
        if (0 < count(new LambdaQueryWrapper<DataSource>().eq(DataSource::getDsName, dsName))) {
            throw new ParamErrorException("数据源" + dsName + "已存在");
        }
    }




     /**
     * 数据源测试连接
     *
     * @param dataSourceConnectDto
     * @return
     * @throws Exception
     */
    @Override
    public boolean connectDataSource(DataSourceConnectDto dataSourceConnectDto) throws Exception{
        log.info("测试数据源连接");
        if(dataSourceConnectDto.getId() == null){
            throw new ParamErrorException("数据源ID不能为空");
        }


        DataSource ds = getById(dataSourceConnectDto.getId());
        if(ds == null){
            throw new ParamErrorException("数据源不存在");
        }

        // 返回明文信息
        ds.setUsername(Sm4Util.decode(ds.getUsername()))
                .setPassword(Sm4Util.decode(ds.getPassword()));

        DataSourceTestDTO dto = new DataSourceTestDTO();
        dto.setUsername(ds.getUsername())
                .setPassword(ds.getPassword())
                .setJdbcUrl(ds.getJdbcUrl())
                .setDriverClass(ds.getDriverClass());

        log.info("测试数据源连接：{}", dto);
        return connectDataSource(dto);
    }



    private boolean connectDataSource(DataSourceTestDTO dto) throws Exception {
        return testConnection(dto.getDriverClass(), dto.getJdbcUrl(), dto.getUsername(), dto.getPassword());
    }

}
