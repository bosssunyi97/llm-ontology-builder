package com.cmict.dbapi.constant;

/**
 * 数据服务缓存
 *
 * @author wangzh
 * @version 2023/8/29
 * @since 2023/8/29
 */
public interface DbApiCache {

    /**
     * 数据源缓存
     */
    String DS = "dbapi:datasource:";

    /**
     * 数据接口缓存
     */
    String API = "dbapi:data-api:";

    /**
     * 数据接口返回结果缓存
     */
    String API_RESULT = "dbapi:result:";

    /**
     * 用户接口关联缓存
     */
    String USER_API = "dbapi:user-api:";

    /**
     * 用户令牌关联缓存
     */
    String USER_KEY = "dbapi:user-key:";

    /**
     * 首页仪表盘缓存
     */
    String DASHBOARD = "dbapi:dashboard:";

    /**
     * 首页统计数据缓存
     */
    String KEY_DASHBOARD_STATS = DASHBOARD + "stats";

    /**
     * 数据源统计缓存
     */
    String KEY_DASHBOARD_DATA_SOURCE_STATS = DASHBOARD + "data-source-stats";

    /**
     * 主题目录统计缓存
     */
    String KEY_DASHBOARD_THEME_CATALOG_STATS = DASHBOARD + "theme-catalog-stats";

    /**
     * 指标定义统计缓存
     */
    String KEY_DASHBOARD_INDICATOR_DEFINITION_STATS = DASHBOARD + "indicator-definition-stats";

    /**
     * 指标服务统计缓存
     */
    String KEY_DASHBOARD_INDICATOR_SERVICE_STATS = DASHBOARD + "indicator-service-stats";

}
