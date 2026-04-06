package com.cmict.dbapi.constant;

/**
 * 权限编码
 *
 * @author wangzh
 * @version 2022/6/30
 * @since 2022/6/30
 */
public interface DbApiPermissionCode {



    /**
     * 数据服务权限
     */
    interface DbApi {

        /**
         * 数据服务
         */
        String DBAPI = "dbapi";

        /**
         * 数据源查询
         */
        String DBAPI_DATASOURCE = "dbapi_datasource";

        /**
         * 数据源编辑
         */
        String DBAPI_DATASOURCE_EDIT = "dbapi_datasource_edit";

        /**
         * 接口模块查询
         */
        String DBAPI_MODULE = "dbapi_module";

        /**
         * 接口模块编辑
         */
        String DBAPI_MODULE_EDIT = "dbapi_module_edit";

        /**
         * 数据接口查询
         */
        String DBAPI_API = "dbapi_api";

        /**
         * 数据接口编辑
         */
        String DBAPI_API_EDIT = "dbapi_api_edit";

        /**
         * 服务目录管理
         */
        String DBAPI_CATALOG_MANAGE = "dbapi_catalog_manage";

        /**
         * 用户配置接口权限
         */
        String DBAPI_USER_API = "dbapi_user_api";

    }

}
