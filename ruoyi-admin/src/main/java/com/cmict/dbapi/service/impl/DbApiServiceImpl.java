package com.cmict.dbapi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.ReUtil;
import cn.hutool.core.util.StrUtil;
import com.cmict.dbapi.constant.DbApiCache;
import com.cmict.dbapi.constant.ParamFieldTypeEnum;
import com.cmict.dbapi.constant.ResultTypeEnum;
import com.cmict.dbapi.model.vo.ApiParamInfo;
import com.cmict.dbapi.model.vo.DataApiInfo;
import com.cmict.dbapi.service.*;
import com.cmict.frame.container.exception.CustomErrorException;
import com.cmict.frame.container.exception.ForbiddenException;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.frame.core.constant.HttpCode;
import com.cmict.frame.mybatisplus.annotation.scope.TenantScope;
import com.cmict.frame.mybatisplus.model.PageData;
import com.cmict.frame.mybatisplus.util.PageUtil;
import com.cmict.frame.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestMethod;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Slf4j
@Service
@TenantScope(ignore = true)
public class DbApiServiceImpl implements IDbApiService {

    @Autowired
    private IDataApiService iDataApiService;

    @Autowired
    private IUserApiService iUserApiService;

    @Autowired
    private ISqlExecutingService iSqlExecutingService;

    @Autowired
    private IUserKeyService iUserKeyService;

    @Autowired
    private RedisUtil redisUtil;

    @SuppressWarnings("unchecked")
    @Override
    public <T> T queryData(RequestMethod method, String code, Map<String, Object> param, Integer anonymous)
            throws Exception {
        DataApiInfo apiInfo = iDataApiService.getDataApiCache(code);
        if (apiInfo == null || ObjectUtil.notEqual(anonymous, apiInfo.getAnonymous())) {
            throw new CustomErrorException(HttpCode.NOT_FOUND);
        } else if (!method.toString().equalsIgnoreCase(apiInfo.getRequestMethod())) {
            throw new CustomErrorException(HttpCode.METHOD_NOT_ALLOWED);
        } else if (1 == apiInfo.getDisabled()) {
            throw new CustomErrorException(HttpCode.FORBIDDEN, "接口已禁用");
        } else if (0 == apiInfo.getAnonymous() && 0 == apiInfo.getOpenFlag()) {
            checkPermission(apiInfo.getId());
        }
        // 权限查询
        // 1. 检查Key是否存在
        String key = (String) param.get("key");
        if (key == null) {
            throw new CustomErrorException(HttpCode.FORBIDDEN, "未输入用户密匙");
        }
        // 2. 获取并验证用户ID
        String userId = iUserKeyService.getUserId(key);
        if (StrUtil.isBlank(userId)) {
            throw new CustomErrorException(HttpCode.FORBIDDEN, "未查询到相应用户");
        }
        // 3. 获取并验证API权限列表
        List<Long> apiList = iUserApiService.getUserApiList(userId);
        if (CollUtil.isEmpty(apiList) || !apiList.contains(apiInfo.getId())) {
            throw new CustomErrorException(HttpCode.FORBIDDEN, "该用户无访问权限");
        }

        Map<String, ApiParamInfo> apiParamMap = checkParams(param, apiInfo.getParams());
        ResultTypeEnum resultType = ResultTypeEnum.getEnum(apiInfo.getResultType());
        // 使用缓存时，优先返回缓存数据
        if (apiInfo.getCacheDuration() > 0 && redisUtil.hasKey(DbApiCache.API_RESULT, code)) {
            switch (resultType) {
                case OBJECT:
                    return (T) redisUtil.getObject(DbApiCache.API_RESULT, code, Object.class);
                case MAP:
                    return (T) redisUtil.getObject(DbApiCache.API_RESULT, code, Map.class);
                case LIST_OBJECT:
                    return (T) redisUtil.getList(DbApiCache.API_RESULT, code, Object.class);
                case LIST_MAP:
                    return (T) redisUtil.getList(DbApiCache.API_RESULT, code, Map.class);
                case LIST_EXCEL:
                    return (T) redisUtil.getList(DbApiCache.API_RESULT, code, Map.class);
                case PAGE:
                    return (T) redisUtil.getObject(DbApiCache.API_RESULT, code, PageData.class);
                default:
                    return null;
            }
        }
        // 执行sql查询
        Map map = convertParamType(param, apiParamMap);
        String sql = apiInfo.getExecutedSql();
        boolean scripted = ObjectUtil.equal(1, apiInfo.getScripted());
        T result = null;
        switch (resultType) {
            case OBJECT:
                result = (T) iSqlExecutingService.getObject(apiInfo.getDsId(), sql, map, scripted);
                break;
            case MAP:
                result = (T) iSqlExecutingService.queryMap(apiInfo.getDsId(), sql, map, scripted);
                break;
            case LIST_OBJECT:
                result = (T) iSqlExecutingService.listObjects(apiInfo.getDsId(), sql, map, scripted);
                break;
            case LIST_MAP:
                result = (T) iSqlExecutingService.queryList(apiInfo.getDsId(), sql, map, scripted);
                break;
            case LIST_EXCEL:
                result = (T) iSqlExecutingService.queryList(apiInfo.getDsId(), sql, map, scripted);
                break;
            case PAGE:
                result = (T) PageUtil.convert(iSqlExecutingService.queryPage(apiInfo.getDsId(), sql,
                        apiInfo.getCountSql(), map, scripted));
                break;
            default:
                break;
        }
        // 使用缓存时，缓存返回数据
        if (apiInfo.getCacheDuration() > 0) {
            redisUtil.put(DbApiCache.API_RESULT, code, result, apiInfo.getCacheDuration(), TimeUnit.SECONDS);
        }
        return result;
    }

    /**
     * 校验权限
     *
     * @param apiId
     */
    private void checkPermission(Long apiId) {
        List<Long> userApiIds = iUserApiService.getUserApiList(AuthInfoUtil.getUserId().toString());
        if (!CollUtil.contains(userApiIds, apiId)) {
            throw new ForbiddenException();
        }
    }

    /**
     * 校验入参
     *
     * @param param
     * @param apiParams
     * @return
     * @throws Exception
     */
    private Map<String, ApiParamInfo> checkParams(Map<String, Object> param, List<ApiParamInfo> apiParams)
            throws Exception {
        Map<String, ApiParamInfo> apiParamMap = MapUtil.newHashMap();
        if (MapUtil.isEmpty(param)) {
            return apiParamMap;
        }
        if (CollUtil.isNotEmpty(apiParams)) {
            for (ApiParamInfo apiParam : apiParams) {
                apiParamMap.put(apiParam.getParamField(), apiParam);
                if (1 == apiParam.getRequired()) {
                    Object value = param.get(apiParam.getParamField());
                    if (value == null || StrUtil.isBlank(value.toString())) {
                        throw new ParamErrorException(apiParam.getParamName() + "不能为空");
                    }
                }
            }
            for (String field : param.keySet()) {
                ApiParamInfo apiParam = apiParamMap.get(field);
                if (apiParam != null) {
                    Object value = param.get(field);
                    ParamFieldTypeEnum fieldType = ParamFieldTypeEnum.getEnum(apiParam.getFieldType());
                    if (fieldType != null && value != null && StrUtil.isNotBlank(value.toString())) {
                        if (!matchRegex(value, fieldType, apiParam.getRegularExpression())) {
                            throw new ParamErrorException(apiParam.getParamName() + "格式错误");
                        }
                        checkSize(value, fieldType, apiParam);
                    }
                }
            }
        }
        return apiParamMap;
    }

    /**
     * 校验正则
     *
     * @param value
     * @param fieldType
     * @param regex
     * @return
     */
    private boolean matchRegex(Object value, ParamFieldTypeEnum fieldType, String regex) {
        switch (fieldType) {
            case STRING:
            case INT:
            case LONG:
            case DOUBLE:
            case BOOL:
                return StrUtil.isBlank(regex) || ReUtil.isMatch(regex, value.toString());
            case ARRAY_STRING:
            case ARRAY_INT:
            case ARRAY_LONG:
            case ARRAY_DOUBLE:
                if (StrUtil.isNotBlank(regex)) {
                    List<String> valueList = StrUtil.splitTrim(value.toString(), ",")
                            .stream().distinct().collect(Collectors.toList());
                    for (String str : valueList) {
                        if (!ReUtil.isMatch(regex, str)) {
                            return false;
                        }
                    }
                }
                return true;
            default:
                return true;
        }
    }

    /**
     * 校验大小
     *
     * @param value
     * @param fieldType
     * @param apiParam
     * @throws Exception
     */
    private void checkSize(Object value, ParamFieldTypeEnum fieldType, ApiParamInfo apiParam) throws Exception {
        switch (fieldType) {
            case STRING:
                checkStrLength(value.toString(), apiParam);
                break;
            case INT:
            case LONG:
                checkLongValue(value.toString(), apiParam);
                break;
            case DOUBLE:
                checkDoubleValue(value.toString(), apiParam);
                break;
            case ARRAY_STRING: {
                List<String> valueList = StrUtil.splitTrim(value.toString(), ",")
                        .stream().distinct().collect(Collectors.toList());
                for (String str : valueList) {
                    checkStrLength(str, apiParam);
                }
                break;
            }
            case ARRAY_INT:
            case ARRAY_LONG: {
                List<String> valueList = StrUtil.splitTrim(value.toString(), ",")
                        .stream().distinct().collect(Collectors.toList());
                for (String str : valueList) {
                    checkLongValue(str, apiParam);
                }
                break;
            }
            case ARRAY_DOUBLE: {
                List<String> valueList = StrUtil.splitTrim(value.toString(), ",")
                        .stream().distinct().collect(Collectors.toList());
                for (String str : valueList) {
                    checkDoubleValue(str, apiParam);
                }
                break;
            }
            default:
                break;
        }
    }

    /**
     * 校验字符串长度
     *
     * @param str
     * @param apiParam
     * @throws Exception
     */
    private void checkStrLength(String str, ApiParamInfo apiParam) throws Exception {
        int length = str.length();
        if (StrUtil.isNotBlank(apiParam.getMinSize())) {
            int min = Integer.parseInt(apiParam.getMinSize());
            if (min > length) {
                throw new ParamErrorException(apiParam.getParamName() + "长度不能小于" + apiParam.getMinSize() + "个字符");
            }
        }
        if (StrUtil.isNotBlank(apiParam.getMaxSize())) {
            int max = Integer.parseInt(apiParam.getMinSize());
            if (max < length) {
                throw new ParamErrorException(apiParam.getParamName() + "长度不能超过" + apiParam.getMaxSize() + "个字符");
            }
        }
    }

    /**
     * 校验long值大小
     *
     * @param value
     * @param apiParam
     * @throws Exception
     */
    private void checkLongValue(String value, ApiParamInfo apiParam) throws Exception {
        long num = Long.parseLong(value);
        if (StrUtil.isNotBlank(apiParam.getMinSize())) {
            long min = Long.parseLong(apiParam.getMinSize());
            if (min > num) {
                throw new ParamErrorException(apiParam.getParamName() + "不能小于" + apiParam.getMinSize());
            }
        }
        if (StrUtil.isNotBlank(apiParam.getMaxSize())) {
            long max = Long.parseLong(apiParam.getMinSize());
            if (max < num) {
                throw new ParamErrorException(apiParam.getParamName() + "不能大于" + apiParam.getMaxSize());
            }
        }
    }

    /**
     * 校验double值大小
     *
     * @param value
     * @param apiParam
     * @throws Exception
     */
    private void checkDoubleValue(String value, ApiParamInfo apiParam) throws Exception {
        double num = Double.parseDouble(value);
        if (StrUtil.isNotBlank(apiParam.getMinSize())) {
            double min = Double.parseDouble(apiParam.getMinSize());
            if (min > num) {
                throw new ParamErrorException(apiParam.getParamName() + "不能小于" + apiParam.getMinSize());
            }
        }
        if (StrUtil.isNotBlank(apiParam.getMaxSize())) {
            double max = Double.parseDouble(apiParam.getMinSize());
            if (max < num) {
                throw new ParamErrorException(apiParam.getParamName() + "不能大于" + apiParam.getMaxSize());
            }
        }
    }

    /**
     * 转换参数类型
     *
     * @param param
     * @param apiParamMap
     * @return
     */
    @SuppressWarnings("unchecked")
    private Map convertParamType(Map<String, Object> param, Map<String, ApiParamInfo> apiParamMap) {
        Map map = MapUtil.newHashMap();
        if (MapUtil.isEmpty(param)) {
            return map;
        }
        for (String field : param.keySet()) {
            Object value = param.get(field);
            if (value != null && StrUtil.isNotBlank(value.toString())) {
                ApiParamInfo apiParam = apiParamMap.get(field);
                if (apiParam != null) {
                    ParamFieldTypeEnum fieldType = ParamFieldTypeEnum.getEnum(apiParam.getFieldType());
                    if (fieldType != null) {
                        switch (fieldType) {
                            case STRING:
                                map.put(field, value.toString());
                                break;
                            case INT:
                                map.put(field, Integer.parseInt(value.toString()));
                                break;
                            case LONG:
                                map.put(field, Long.parseLong(value.toString()));
                                break;
                            case DOUBLE:
                                map.put(field, Double.parseDouble(value.toString()));
                                break;
                            case BOOL:
                                map.put(field, Boolean.parseBoolean(value.toString()));
                                break;
                            case ARRAY_STRING: {
                                List<String> strList = StrUtil.splitTrim(value.toString(), ",")
                                        .stream().distinct().collect(Collectors.toList());
                                map.put(field, strList);
                                break;
                            }
                            case ARRAY_INT: {
                                List<String> strList = StrUtil.splitTrim(value.toString(), ",")
                                        .stream().distinct().collect(Collectors.toList());
                                List<Integer> intList = new ArrayList<>();
                                strList.forEach(str -> intList.add(Integer.parseInt(str)));
                                map.put(field, intList);
                                break;
                            }
                            case ARRAY_LONG: {
                                List<String> strList = StrUtil.splitTrim(value.toString(), ",")
                                        .stream().distinct().collect(Collectors.toList());
                                List<Long> longList = new ArrayList<>();
                                strList.forEach(str -> longList.add(Long.parseLong(str)));
                                map.put(field, longList);
                                break;
                            }
                            case ARRAY_DOUBLE: {
                                List<String> strList = StrUtil.splitTrim(value.toString(), ",")
                                        .stream().distinct().collect(Collectors.toList());
                                List<Double> doubleList = new ArrayList<>();
                                strList.forEach(str -> doubleList.add(Double.parseDouble(str)));
                                map.put(field, doubleList);
                                break;
                            }
                            default:
                                map.put(field, value.toString());
                                break;
                        }
                    } else {
                        map.put(field, value.toString());
                    }
                } else {
                    map.put(field, value.toString());
                }
            } else {
                map.put(field, value);
            }
        }
        return map;
    }
}
