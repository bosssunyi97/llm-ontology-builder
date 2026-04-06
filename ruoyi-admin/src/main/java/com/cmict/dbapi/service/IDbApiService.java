package com.cmict.dbapi.service;

import org.springframework.web.bind.annotation.RequestMethod;

import java.util.Map;

/**
 * 数据接口 服务类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
public interface IDbApiService {

    /**
     * 数据查询
     *
     * @param method
     * @param code
     * @param param
     * @param anonymous
     * @param <T>
     * @return
     * @throws Exception
     */
    <T> T queryData(RequestMethod method, String code, Map<String, Object> param, Integer anonymous) throws Exception;

}
