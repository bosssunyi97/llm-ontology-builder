package com.cmict.dbapi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.cmict.dbapi.constant.DataSourceEnum;
import com.cmict.dbapi.constant.DbApiCache;
import com.cmict.dbapi.constant.MetricConstant;
import com.cmict.dbapi.constant.MetricTypeEnum;
import com.cmict.dbapi.entity.*;
import com.cmict.dbapi.feign.AdminFeign;
import com.cmict.dbapi.mapper.*;
import com.cmict.dbapi.model.vo.*;
import com.cmict.dbapi.service.IDashboardService;
import com.cmict.frame.admin.model.vo.DictItemInfo;
import com.cmict.frame.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * <p>
 * 首页仪表盘服务实现类
 * </p>
 *
 * @author lilusi
 * @since 2025-12-17
 */
@Slf4j
@Service
public class DashboardServiceImpl implements IDashboardService {

    @Autowired
    private DataSourceMapper dataSourceMapper;

    @Autowired
    private ApiCatalogMapper apiCatalogMapper;

    @Autowired
    private ApiMetricMapper apiMetricMapper;

    @Autowired
    private IndicatorDatabindingMapper indicatorDatabindingMapper;

    @Autowired
    private DataApiMapper dataApiMapper;

    @Autowired
    private ServiceLogMapper serviceLogMapper;

    @Autowired
    private RedisUtil redisUtil;

    @Autowired
    private AdminFeign adminFeign;

    // 缓存时间：5分钟
    private static final long CACHE_EXPIRE_MINUTES = 5;

    @Override
    public DashboardStatsVo getDashboardStats() {
        String cacheKey = DbApiCache.KEY_DASHBOARD_STATS;
        DashboardStatsVo cachedData = redisUtil.getObject(cacheKey, DashboardStatsVo.class);

        if (cachedData != null) {
            log.info("从缓存获取首页统计数据");
            return cachedData;
        }

        log.info("重新计算首页统计数据");
        DashboardStatsVo stats = new DashboardStatsVo();

        // 1. 业务梳理 - 接入数据源数量
        stats.setDataSourceStats(getDataSourceStats());

        // 2. 接入数据源 - 主题目录数量
        stats.setThemeCatalogStats(getThemeCatalogStats());

        // 3. 指标定义 - 指标定义数量
        stats.setIndicatorDefinitionStats(getIndicatorDefinitionStats());

        // 4. 指标数据挂接和指标服务调用
        stats.setIndicatorServiceStats(getIndicatorServiceStats());

        // 缓存数据
        redisUtil.put(cacheKey, stats, CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        return stats;
    }

    @Override
    public DataSourceStatsVo getDataSourceStats() {
        String cacheKey = DbApiCache.KEY_DASHBOARD_DATA_SOURCE_STATS;
        DataSourceStatsVo cachedData = redisUtil.getObject(cacheKey, DataSourceStatsVo.class);

        if (cachedData != null) {
            return cachedData;
        }

        DataSourceStatsVo stats = new DataSourceStatsVo();

        try {
            // 查询所有数据源
            LambdaQueryWrapper<DataSource> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(DataSource::getDeleted, 0);
            List<DataSource> dataSources = dataSourceMapper.selectList(wrapper);

            // 总数
            int totalCount = CollUtil.isNotEmpty(dataSources) ? dataSources.size() : 0;
            stats.setTotal(totalCount);

            // 按类型统计
            if (CollUtil.isNotEmpty(dataSources)) {
                Map<String, Long> typeCounts = dataSources.stream()
                        .collect(Collectors.groupingBy(
                                DataSource::getDbType,
                                Collectors.counting()
                        ));

                Map<String, DataSourceStatsVo.DataSourceTypeStats> typeStats = new LinkedHashMap<>();
                for (Map.Entry<String, Long> entry : typeCounts.entrySet()) {
                    String dbType = entry.getKey();
                    Long count = entry.getValue();
                    double percentage = totalCount > 0 ? (count * 100.0 / totalCount) : 0;

                    DataSourceStatsVo.DataSourceTypeStats typeInfo = new DataSourceStatsVo.DataSourceTypeStats();
                    typeInfo.setCount(count);
                    typeInfo.setPercentage(String.format("%.1f%%", percentage));
                    typeStats.put(dbType, typeInfo);
                }

                stats.setTypes(typeStats);
            } else {
                stats.setTypes(Collections.emptyMap());
            }

            // 从字典中查询所有的数据库类型
            List<DictItemInfo> dictItemInfoList = adminFeign.getDictItems(MetricConstant.DICT_CODE_DB_TYPE);
            Map<String, String> dbTypeMap = dictItemInfoList.stream()
                    .collect(Collectors.toMap(DictItemInfo::getItemValue, DictItemInfo::getItemName));
            // 为stats补充数量为0 的数据库类型统计结果
            for (String dbType : dbTypeMap.keySet()) {
                if (!stats.getTypes().containsKey(dbType)) {
                    DataSourceStatsVo.DataSourceTypeStats typeInfo = new DataSourceStatsVo.DataSourceTypeStats(0L, "0.0%");
                    stats.getTypes().put(dbType, typeInfo);
                }
            }

            // 缓存数据
            redisUtil.put(cacheKey, stats, CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        } catch (Exception e) {
            log.error("获取数据源统计失败", e);
            stats.setTotal(0);
            stats.setTypes(Collections.emptyMap());
        }

        return stats;
    }

    /**
     * 获取主题目录统计信息
     * <p>
     * 该方法用于获取系统中所有主题目录的统计数据，包括：
     * - 主题目录总数
     * - 按状态分类的主题目录数量统计
     * </p>
     * <p>
     * 数据缓存策略：
     * - 首次查询时从数据库获取数据并缓存
     * - 后续查询直接返回缓存数据
     * - 缓存有效期为CACHE_EXPIRE_MINUTES分钟
     * </p>
     *
     * @return ThemeCatalogStatsVo 主题目录统计信息对象，包含总数和状态统计
     */
    @Override
    public ThemeCatalogStatsVo getThemeCatalogStats() {
        String cacheKey = DbApiCache.KEY_DASHBOARD_THEME_CATALOG_STATS;
        ThemeCatalogStatsVo cachedData = redisUtil.getObject(cacheKey, ThemeCatalogStatsVo.class);

        if (cachedData != null) {
            return cachedData;
        }

        ThemeCatalogStatsVo stats = new ThemeCatalogStatsVo();

        try {
            // 查询所有主题目录
            LambdaQueryWrapper<ApiCatalog> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ApiCatalog::getDeleted, 0);
            List<ApiCatalog> catalogs = apiCatalogMapper.selectList(wrapper);

            // 总数
            int totalCount = CollUtil.isNotEmpty(catalogs) ? catalogs.size() : 0;
            stats.setTotal(totalCount);

            // 如果有分类信息，可以进一步统计
            if (CollUtil.isNotEmpty(catalogs)) {
                // 按状态统计
                Map<String, Long> statusCounts = catalogs.stream()
                        .collect(Collectors.groupingBy(
                                catalog -> catalog.getCatalogName() != null ? catalog.getCatalogName().toString() : "未知",
                                Collectors.counting()
                        ));
                stats.setStatus(statusCounts);
            }

            // 缓存数据
            redisUtil.put(cacheKey, stats, CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        } catch (Exception e) {
            log.error("获取主题目录统计失败", e);
            stats.setTotal(0);
            stats.setStatus(Collections.emptyMap());
        }

        return stats;
    }

    @Override
    public IndicatorDefinitionStatsVo getIndicatorDefinitionStats() {
        String cacheKey = DbApiCache.KEY_DASHBOARD_INDICATOR_DEFINITION_STATS;
        IndicatorDefinitionStatsVo cachedData = redisUtil.getObject(cacheKey, IndicatorDefinitionStatsVo.class);

        if (cachedData != null) {
            return cachedData;
        }

        IndicatorDefinitionStatsVo stats = new IndicatorDefinitionStatsVo();

        try {
            // 查询所有指标定义
            LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ApiMetric::getDeleted, 0);
            List<ApiMetric> metrics = apiMetricMapper.selectList(wrapper);

            // 总数
            int totalCount = CollUtil.isNotEmpty(metrics) ? metrics.size() : 0;
            stats.setTotal(totalCount);

            // 按指标类型统计（使用 MetricTypeEnum）
            Map<String, Long> metricTypeCounts = new HashMap<>();
            if (CollUtil.isNotEmpty(metrics)) {
                metricTypeCounts = metrics.stream()
                        .collect(Collectors.groupingBy(
                                ApiMetric::getMetricType,
                                Collectors.counting()
                        ));
            }

            // 构建指标类型统计信息，包含所有枚举值
            Map<String, IndicatorDefinitionStatsVo.CountPercentageStats> typeStats = new LinkedHashMap<>();
            for (MetricTypeEnum typeEnum : MetricTypeEnum.values()) {
                String typeEnumCode = typeEnum.getCode();
                String typeEnumName = typeEnum.getName();
                Long count = metricTypeCounts.getOrDefault(typeEnumCode, 0L);
                double percentage = totalCount > 0 ? (count * 100.0 / totalCount) : 0;

                IndicatorDefinitionStatsVo.CountPercentageStats typeStat = new IndicatorDefinitionStatsVo.CountPercentageStats();
                typeStat.setCount(count);
                typeStat.setPercentage(String.format("%.1f%%", percentage));
                typeStats.put(typeEnumName, typeStat);
            }
            stats.setDimensionStats(typeStats);

            // 按数据来源统计（使用 DataSourceEnum）
            Map<String, Long> dataSourceCounts = new HashMap<>();
            if (CollUtil.isNotEmpty(metrics)) {
                dataSourceCounts = metrics.stream()
                        .collect(Collectors.groupingBy(
                                ApiMetric::getDataSource,
                                Collectors.counting()
                        ));
            }

            // 构建数据来源统计信息，包含所有枚举值
            Map<String, IndicatorDefinitionStatsVo.CountPercentageStats> dataSourceStats = new LinkedHashMap<>();
            for (DataSourceEnum sourceEnum : DataSourceEnum.values()) {
                String sourceEnumCode = sourceEnum.getCode();
                String sourceEnumName = sourceEnum.getName();
                Long count = dataSourceCounts.getOrDefault(sourceEnumCode, 0L);
                double percentage = totalCount > 0 ? (count * 100.0 / totalCount) : 0;

                IndicatorDefinitionStatsVo.CountPercentageStats sourceStat = new IndicatorDefinitionStatsVo.CountPercentageStats();
                sourceStat.setCount(count);
                sourceStat.setPercentage(String.format("%.1f%%", percentage));
                dataSourceStats.put(sourceEnumName, sourceStat);
            }
            stats.setTypes(dataSourceStats);

            // 缓存数据
            redisUtil.put(cacheKey, stats, CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        } catch (Exception e) {
            log.error("获取指标定义统计失败", e);
            stats.setTotal(0);
            stats.setTypes(Collections.emptyMap());
            stats.setDimensionStats(Collections.emptyMap());
        }

        return stats;
    }


    @Override
    public IndicatorServiceStatsVo getIndicatorServiceStats() {
        String cacheKey = DbApiCache.KEY_DASHBOARD_INDICATOR_SERVICE_STATS;
        IndicatorServiceStatsVo cachedData = redisUtil.getObject(cacheKey, IndicatorServiceStatsVo.class);

        if (cachedData != null) {
            return cachedData;
        }

        IndicatorServiceStatsVo stats = new IndicatorServiceStatsVo();

        try {
            // 指标定义数量统计
            LambdaQueryWrapper<ApiMetric> metricWrapper = new LambdaQueryWrapper<>();
            metricWrapper.eq(ApiMetric::getDeleted, 0);
            List<ApiMetric> metrics = apiMetricMapper.selectList(metricWrapper);
            int totalMetrics = metrics.size();

            // 指标数据挂接统计
            List<Long> metricIds = metrics.stream().map(ApiMetric::getId).collect(Collectors.toList());
            LambdaQueryWrapper<IndicatorDatabinding> bindingWrapper = new LambdaQueryWrapper<>();
            bindingWrapper.eq(IndicatorDatabinding::getDeleted, 0)
                    .in(IndicatorDatabinding::getMetricId, metricIds);
            int connectedCount = Math.toIntExact(indicatorDatabindingMapper.selectCount(bindingWrapper));

            int unconnectedCount = totalMetrics - connectedCount;
            double progress = totalMetrics > 0 ? (connectedCount * 100.0 / totalMetrics) : 0;

            IndicatorServiceStatsVo.IndicatorConnectionsStats bindingStats = new IndicatorServiceStatsVo.IndicatorConnectionsStats();
            bindingStats.setTotal(Math.toIntExact(totalMetrics));
            bindingStats.setConnected(connectedCount);
            bindingStats.setConnectedPercent(String.format("%.1f%%", progress));
            bindingStats.setUnconnected(unconnectedCount);
            bindingStats.setUnconnectedPercent(String.format("%.1f%%", 100 - progress));
            bindingStats.setProgress(String.format("%.1f%%", progress));
            stats.setIndicatorConnections(bindingStats);

            // 指标服务调用统计
            LambdaQueryWrapper<ServiceLog> logWrapper = new LambdaQueryWrapper<>();

            // 最近6个月的调用统计
            Date sixMonthsAgo = DateUtil.offsetMonth(new Date(), -6);
            logWrapper.ge(ServiceLog::getCreatedAt, sixMonthsAgo);

            // 获取有效的APICode列表
            LambdaQueryWrapper<DataApi> apiWrapper = new LambdaQueryWrapper<>();
            apiWrapper.eq(DataApi::getDeleted, 0);
            List<DataApi> apis = dataApiMapper.selectList(apiWrapper);
            List<String> apiCodes = apis.stream().map(DataApi::getApiCode).collect(Collectors.toList());
            logWrapper.in(ServiceLog::getServiceId, apiCodes);

            List<ServiceLog> serviceLogs = serviceLogMapper.selectList(logWrapper);
            int totalCalls = CollUtil.isNotEmpty(serviceLogs) ? serviceLogs.size() : 0;

            // 按月统计调用次数（简化实现）
            Map<String, Long> monthlyCalls = serviceLogs.stream()
                    .collect(Collectors.groupingBy(
                            log -> DateUtil.format(log.getCreatedAt(), "yyyy-MM"),
                            Collectors.counting()
                    ));

            // 生成近6个月的调用数据
            List<Map<String,Long>> monthlyCallData = new ArrayList<>();
            for (int i = 5; i >= 0; i--) {
                String month = DateUtil.format(DateUtil.offsetMonth(new Date(), -i), "yyyy-MM");
                Map<String,Long> monthlyCall = new HashMap<>();
                monthlyCall.put(month, monthlyCalls.getOrDefault(month, 0L));
                monthlyCallData.add(monthlyCall);
            }

            IndicatorServiceStatsVo.IndicatorCallsStats callStats = new IndicatorServiceStatsVo.IndicatorCallsStats();
            callStats.setTotal(totalCalls);
            callStats.setMonthlyCalls(monthlyCallData);
            stats.setIndicatorCalls(callStats);

            // 缓存数据
            redisUtil.put(cacheKey, stats, CACHE_EXPIRE_MINUTES, TimeUnit.MINUTES);

        } catch (Exception e) {
            log.error("获取指标服务统计失败", e);
            IndicatorServiceStatsVo.IndicatorConnectionsStats errorBindingStats = new IndicatorServiceStatsVo.IndicatorConnectionsStats();
            errorBindingStats.setTotal(0);
            errorBindingStats.setConnected(0);
            errorBindingStats.setUnconnected(0);
            errorBindingStats.setProgress("0%");
            stats.setIndicatorConnections(errorBindingStats);

            IndicatorServiceStatsVo.IndicatorCallsStats errorCallStats = new IndicatorServiceStatsVo.IndicatorCallsStats();
            errorCallStats.setTotal(0);

            List<Map<String,Long>> monthlyCallData = new ArrayList<>();
            for (int i = 5; i >= 0; i--) {
                String month = DateUtil.format(DateUtil.offsetMonth(new Date(), -i), "yyyy-MM");
                Map<String,Long> monthlyCall = new HashMap<>();
                monthlyCall.put(month, 0L);
                monthlyCallData.add(monthlyCall);
            }
            errorCallStats.setMonthlyCalls(monthlyCallData);
            stats.setIndicatorCalls(errorCallStats);
        }

        return stats;
    }

    /**
     * 清除仪表盘缓存
     */
    public void clearDashboardCache() {
        redisUtil.delete(DbApiCache.KEY_DASHBOARD_STATS);
        redisUtil.delete(DbApiCache.KEY_DASHBOARD_DATA_SOURCE_STATS);
        redisUtil.delete(DbApiCache.KEY_DASHBOARD_THEME_CATALOG_STATS);
        redisUtil.delete(DbApiCache.KEY_DASHBOARD_INDICATOR_DEFINITION_STATS);
        redisUtil.delete(DbApiCache.KEY_DASHBOARD_INDICATOR_SERVICE_STATS);
        log.info("仪表盘缓存已清除");
    }
}