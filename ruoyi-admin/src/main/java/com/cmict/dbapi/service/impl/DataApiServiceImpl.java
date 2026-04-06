package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DbApiCache;
import com.cmict.dbapi.constant.ParamFieldTypeEnum;
import com.cmict.dbapi.constant.ResultFieldTypeEnum;
import com.cmict.dbapi.constant.ResultTypeEnum;
import com.cmict.dbapi.entity.ApiModule;
import com.cmict.dbapi.entity.ApiParam;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.mapper.DataApiMapper;
import com.cmict.dbapi.model.ao.DataApiParam;
import com.cmict.dbapi.model.dto.DataApiAddDTO;
import com.cmict.dbapi.model.dto.DataApiCheckSqlDTO;
import com.cmict.dbapi.model.dto.DataApiUpdateDTO;
import com.cmict.dbapi.model.vo.ApiParamInfo;
import com.cmict.dbapi.model.vo.DataApiDetails;
import com.cmict.dbapi.model.vo.DataApiInfo;
import com.cmict.dbapi.model.vo.DataApiPageVO;
import com.cmict.dbapi.service.*;
import com.cmict.frame.container.exception.CustomErrorException;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import com.cmict.frame.core.constant.HttpCode;
import com.cmict.frame.core.dictionary.annotation.DictConvert;
import com.cmict.frame.core.model.EnumItem;
import com.cmict.frame.mybatisplus.model.PageParam;
import com.cmict.frame.redis.annotation.RedisCached;
import com.cmict.frame.redis.util.RedisUtil;
import lombok.extern.slf4j.Slf4j;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMethod;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Slf4j
@Service
public class DataApiServiceImpl extends ServiceImpl<DataApiMapper, DataApi> implements IDataApiService {

    private static final List<String> REQUEST_METHOD_LIST = CollUtil.newArrayList(RequestMethod.GET.toString(),
            RequestMethod.POST.toString());

    @Autowired
    private IApiModuleService iApiModuleService;

    @Autowired
    private IApiParamService iApiParamService;

    @Autowired
    private IUserKeyService iUserKeyService;

    @Autowired
    private IDataSourceService iDataSourceService;

    @Autowired
    private ISqlExecutingService iSqlExecutingService;

    @Autowired
    private RedisUtil redisUtil;

    @Value("${dbapi.api-url:/api/anonymous/}")
    private String apiUrl;

    @Override
    public List<EnumItem<String, String>> listRequestMethods() {
        List<EnumItem<String, String>> list = new ArrayList<>();
        for (String requestMethod : REQUEST_METHOD_LIST) {
            list.add(new EnumItem<>(requestMethod, requestMethod));
        }
        return list;
    }

    @Override
    public List<EnumItem<String, String>> listResultTypes() {
        List<EnumItem<String, String>> list = new ArrayList<>();
        for (ResultTypeEnum e : ResultTypeEnum.values()) {
            list.add(new EnumItem<>(e.getType(), e.getType()));
        }
        return list;
    }

    @Override
    public List<EnumItem<String, String>> listParamFieldTypes() {
        List<EnumItem<String, String>> list = new ArrayList<>();
        for (ParamFieldTypeEnum e : ParamFieldTypeEnum.values()) {
            list.add(new EnumItem<>(e.getType(), e.getType()));
        }
        return list;
    }

    @Override
    public List<EnumItem<String, String>> listResultFieldTypes() {
        List<EnumItem<String, String>> list = new ArrayList<>();
        for (ResultFieldTypeEnum e : ResultFieldTypeEnum.values()) {
            list.add(new EnumItem<>(e.getType(), e.getType()));
        }
        return list;
    }

    @DictConvert
    @Override
    public Page<DataApiPageVO> pageDataApi(PageParam cond, DataApiParam param) {
        Page<DataApi> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        LambdaQueryWrapper<DataApi> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StrUtil.isNotBlank(param.getModuleId()), DataApi::getModuleId, param.getModuleId())
                .eq(StrUtil.isNotBlank(param.getDsId()), DataApi::getDsId, param.getDsId())
                .eq(StrUtil.isNotBlank(param.getRequestMethod()), DataApi::getRequestMethod, param.getRequestMethod())
                .eq(StrUtil.isNotBlank(param.getResultType()), DataApi::getResultType, param.getResultType())
                .eq(param.getScripted() != null, DataApi::getScripted, param.getScripted())
                .eq(param.getAnonymous() != null, DataApi::getAnonymous, param.getAnonymous())
                .eq(param.getOpenFlag() != null, DataApi::getOpenFlag, param.getOpenFlag())
                .eq(param.getDisabled() != null, DataApi::getDisabled, param.getDisabled())
                .eq(param.getCatalogId() != null, DataApi::getCatalogId, param.getCatalogId())
                .like(StrUtil.isNotBlank(param.getApiCode()), DataApi::getApiCode, param.getApiCode())
                .like(StrUtil.isNotBlank(param.getApiName()), DataApi::getApiName, param.getApiName())
                .orderBy(true, ObjectUtil.equal(1, cond.getAscFlag()), DataApi::getCreateTime);
        page(page, wrapper);
        Page<DataApiPageVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isNotEmpty(page.getRecords())) {
            result.setRecords(BeanUtil.copyToList(page.getRecords(), DataApiPageVO.class));
        }
        return result;
    }
    @DictConvert
    @Override
    public DataApiDetails getDataApiDetailsByApiCode(String apiCode) {
        LambdaQueryWrapper<DataApi> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DataApi::getApiCode, apiCode);
        DataApi dataApi = getOne(wrapper);
        if (dataApi == null) {
            throw new ParamErrorException("数据接口不存在");
        }

        String key = iUserKeyService.getUserKey(AuthInfoUtil.getUserId().toString());
        if (StrUtil.isBlank(key)) {
            iUserKeyService.createUserKey(AuthInfoUtil.getUserId().toString());
            key = iUserKeyService.getUserKey(AuthInfoUtil.getUserId().toString());
        }
        DataApiDetails details = BeanUtil.copyProperties(dataApi, DataApiDetails.class);
        details.setParams(iApiParamService.getApiParams(details.getId(),
                ResultTypeEnum.getEnum(details.getResultType())));
        ApiModule apiModule = iApiModuleService.getById(details.getModuleId());
        if (apiModule != null) {
            details.setModuleName(apiModule.getModuleName());
        }
        DataSource ds = iDataSourceService.getById(details.getDsId());
        if (ds != null) {
            details.setDsName(ds.getDsName());
        }
        //返回用户key
        details.setKey(key);
        details.setDpiURL(apiUrl+details.getApiCode());
        //如果是导出excle 则地址要换另一个
        if ("List<EXCEL>".equals(dataApi.getResultType())){
            details.setDpiURL(apiUrl+"excel/"+details.getApiCode());
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("key",details.getKey());
        for (ApiParamInfo param : details.getParams()){
            jsonObject.put(param.getParamField(),"");
        }
        details.setUserParam(jsonObject.toJSONString());
        return details;
    }
    @DictConvert
    @Override
    public DataApiDetails getDataApiDetails(Long id) {
        DataApi dataApi = getById(id);
        if (dataApi == null) {
            throw new ParamErrorException("数据接口不存在");
        }

        String key = iUserKeyService.getUserKey(AuthInfoUtil.getUserId().toString());
        if (StrUtil.isBlank(key)) {
            iUserKeyService.createUserKey(AuthInfoUtil.getUserId().toString());
            key = iUserKeyService.getUserKey(AuthInfoUtil.getUserId().toString());
        }
        DataApiDetails details = BeanUtil.copyProperties(dataApi, DataApiDetails.class);
        details.setParams(iApiParamService.getApiParams(details.getId(),
                ResultTypeEnum.getEnum(details.getResultType())));
        ApiModule apiModule = iApiModuleService.getById(details.getModuleId());
        if (apiModule != null) {
            details.setModuleName(apiModule.getModuleName());
        }
        DataSource ds = iDataSourceService.getById(details.getDsId());
        if (ds != null) {
            details.setDsName(ds.getDsName());
        }
        //返回用户key
        details.setKey(key);
        details.setDpiURL(apiUrl+details.getApiCode());
        //如果是导出excle 则地址要换另一个
        if ("List<EXCEL>".equals(dataApi.getResultType())){
            details.setDpiURL(apiUrl+"excel/"+details.getApiCode());
        }
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("key",details.getKey());
        for (ApiParamInfo param : details.getParams()){
            jsonObject.put(param.getParamField(),"");
        }
        details.setUserParam(jsonObject.toJSONString());
        return details;
    }

    public class UserParam {
        private String key;
        private Map<String, String> dynamicParams = new HashMap<>();

        // 构造函数、Getter/Setter
        public void addParam(String paramName, String value) {
            dynamicParams.put(paramName, value);
        }
    }

    @RedisCached(name = DbApiCache.API, key = "#code", unless = "#result == null", expires = 24, timeUnit = TimeUnit.HOURS)
    @Override
    public DataApiInfo getDataApiCache(String code) {
        LambdaQueryWrapper<DataApi> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DataApi::getApiCode, code)
                .last("limit 1");
        DataApi dataApi = getOne(wrapper, false);
        if (dataApi==null){
            throw new CustomErrorException(HttpCode.FORBIDDEN, "服务编码不存在");
        }
        DataApiInfo apiInfo = BeanUtil.copyProperties(dataApi, DataApiInfo.class);
        apiInfo.setParams(iApiParamService.getApiParams(apiInfo.getId(),
                ResultTypeEnum.getEnum(apiInfo.getResultType())));
        return apiInfo;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean addDataApi(DataApiAddDTO dto) throws Exception {
        dto.setAnonymous(1);
        checkApiName(dto.getApiName());
        checkApiCode(dto.getApiCode());
        DataApi dataApi = BeanUtil.copyProperties(dto, DataApi.class);
        if ( ! dataApi.getApiCode().contains("-")){//如果不包含-，说明直接新增的服务,包含代表是通过指标绑定过来的接口
            dataApi.setApiCode(dataApi.getApiCode()+LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMddHHmm")));
        }
        dataApi.createDefaultInfo();
        checkEnum(dataApi);
        List<ApiParam> paramList = iApiParamService.checkApiParams(dataApi.getId(), dto.getParams());
        if (!save(dataApi)) {
            throw new RuntimeException("保存数据接口失败");
        }
        if (CollUtil.isNotEmpty(dto.getParams())) {
            if (!iApiParamService.addApiParams(dataApi.getId(), paramList, false)) {
                throw new RuntimeException("保存数据接口参数失败");
            }
        }
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean updateDataApi(DataApiUpdateDTO dto) throws Exception {
        DataApi old = getById(dto.getId());
        if (old == null) {
            throw new ParamErrorException("数据接口不存在");
        }
        if (!StrUtil.equalsIgnoreCase(dto.getApiName(), old.getApiName())) {
            checkApiName(dto.getApiName());
        }
        if (!StrUtil.equalsIgnoreCase(dto.getApiCode(), old.getApiCode())) {
            checkApiCode(dto.getApiCode());
            if (! dto.getApiCode().contains("-")){//如果不包含-，说明直接新增的服务,包含代表是通过指标绑定过来的接口
                dto.setApiCode(dto.getApiCode()+LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("yyyyMMddHHmm")));
            }
        }
        DataApi dataApi = BeanUtil.copyProperties(dto, DataApi.class);
//        checkEnum(dataApi);
        List<ApiParam> paramList = iApiParamService.checkApiParams(dataApi.getId(), dto.getParams());
        if (!updateById(dataApi)) {
            throw new RuntimeException("更新数据接口失败");
        }
            if (!iApiParamService.addApiParams(dataApi.getId(), paramList, true)) {
                throw new RuntimeException("更新数据接口参数失败");
            }
        // 清除缓存
        redisUtil.delete(DbApiCache.API, dataApi.getApiCode());
        return true;
    }

    @Override
    public boolean disableDataApi(List<String> idList, Integer disabled) {
        List<DataApi> apiList = listByIds(idList);
        if (CollUtil.isNotEmpty(apiList)) {
            List<String> apiCodes = new ArrayList<>();
            List<DataApi> params = new ArrayList<>();
            apiList.forEach(dataApi -> {
                apiCodes.add(dataApi.getApiCode());
                params.add(new DataApi().setId(dataApi.getId()).setDisabled(disabled));
            });
            if (!updateBatchById(params)) {
                log.error("更新数据接口失败");
                return false;
            }
            // 清除缓存
            redisUtil.delete(DbApiCache.API, apiCodes);
        }
        return true;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean deleteDataApi(List<String> idList) {
        List<DataApi> apiList = listByIds(idList);
        if (CollUtil.isNotEmpty(apiList)) {
            List<String> apiCodes = new ArrayList<>();
            List<Long> apiIds = new ArrayList<>();
            apiList.forEach(dataApi -> {
                apiCodes.add(dataApi.getApiCode());
                apiIds.add(dataApi.getId());
            });
            if (!removeBatchByIds(apiIds)) {
                throw new RuntimeException("删除数据接口失败");
            }
            // 删除接口参数
            Long count = iApiParamService.count(new LambdaQueryWrapper<ApiParam>().in(ApiParam::getApiId, apiIds));
            if (count > 0 && !iApiParamService.remove(new LambdaQueryWrapper<ApiParam>().in(ApiParam::getApiId, apiIds))) {
                throw new RuntimeException("删除接口参数失败");
            }
            // 清除缓存
            redisUtil.delete(DbApiCache.API, apiCodes);
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void checkDataApiSql(DataApiCheckSqlDTO dto) throws Exception {
        List<ApiParam> paramList = iApiParamService.checkApiParams(null, dto.getParams());
        DataApi dataApi = BeanUtil.copyProperties(dto, DataApi.class);
        checkApiSql(dataApi, paramList);
    }

    /**
     * 校验接口名称唯一性
     *
     * @param apiName
     * @throws Exception
     */
    private void checkApiName(String apiName) throws Exception {
        if (0 < count(new LambdaQueryWrapper<DataApi>().eq(DataApi::getApiName, apiName))) {
            throw new ParamErrorException("接口名称" + apiName + "已存在");
        }
    }

    /**
     * 校验接口编码唯一性
     *
     * @param apiCode
     * @throws Exception
     */
    private void checkApiCode(String apiCode) throws Exception {
        if (0 < count(new LambdaQueryWrapper<DataApi>().eq(DataApi::getApiCode, apiCode))) {
            throw new ParamErrorException("接口编码" + apiCode + "已存在");
        }
    }

    /**
     * 校验枚举类
     *
     * @param dataApi
     * @throws Exception
     */
    private void checkEnum(DataApi dataApi) throws Exception {
        // 校验请求方式
        boolean wrong = true;
        for (String requestMethod : REQUEST_METHOD_LIST) {
            if (requestMethod.equalsIgnoreCase(dataApi.getRequestMethod())) {
                dataApi.setRequestMethod(requestMethod);
                wrong = false;
                break;
            }
        }
        if (wrong) {
            throw new ParamErrorException("请求方式错误，不支持" + dataApi.getRequestMethod() + "请求");
        }
        // 校验返回类型
        ResultTypeEnum resultType = ResultTypeEnum.getEnum(dataApi.getResultType());
        dataApi.setResultType(resultType.getType());
        if (ResultTypeEnum.PAGE != resultType) {
            dataApi.setCountSql("");
        }
        // 匿名接口皆为开放API
        if (1 == dataApi.getAnonymous()) {
            dataApi.setOpenFlag(1);
        }
    }

    /**
     * 校验接口sql
     *
     * @param dataApi
     * @param paramList
     * @throws Exception
     */
    @SuppressWarnings("unchecked")
    private void checkApiSql(DataApi dataApi, List<ApiParam> paramList) throws Exception {
        Map param = MapUtil.newHashMap();
        if (CollUtil.isNotEmpty(paramList)) {
            for (ApiParam apiParam : paramList) {
                ParamFieldTypeEnum fieldType = ParamFieldTypeEnum.getEnum(apiParam.getFieldType());
                if (fieldType == null) {
                    param.put(apiParam.getParamField(), "");
                } else {
                    switch (fieldType) {
                        case ARRAY_STRING:
                            param.put(apiParam.getParamField(), CollUtil.newArrayList(""));
                            break;
                        case INT:
                        case LONG:
                        case DOUBLE:
                            param.put(apiParam.getParamField(), 0);
                            break;
                        case ARRAY_INT:
                        case ARRAY_LONG:
                        case ARRAY_DOUBLE:
                            param.put(apiParam.getParamField(), CollUtil.newArrayList(0));
                            break;
                        default:
                            param.put(apiParam.getParamField(), "");
                            break;
                    }
                }
            }
        }
        boolean scripted = ObjectUtil.equal(1, dataApi.getScripted());
        String error = checkSql(dataApi.getExecutedSql(), param, scripted);
        if (StrUtil.isNotBlank(error)) {
            throw new ParamErrorException("查询sql错误，" + error);
        }
        if (StrUtil.isNotBlank(dataApi.getCountSql())) {
            error = checkSql(dataApi.getCountSql(), param, scripted);
            if (StrUtil.isNotBlank(error)) {
                throw new ParamErrorException("自定义计数sql错误，" + error);
            }
        }
    }

    /**
     * 校验sql
     *
     * @param oriSql
     * @param param
     * @param scripted
     * @return
     */
    private String checkSql(String oriSql, Map param, boolean scripted) {
        try {
            String sql = scripted ? iSqlExecutingService.parseSqlScript(oriSql, param, true) : oriSql;
            sql = iSqlExecutingService.parseSqlParam(sql, param);
            Statement statement = CCJSqlParserUtil.parse(sql);
            if (statement instanceof Select) {
                return null;
            } else {
                return "仅支持使用select语句";
            }
        } catch (JSQLParserException e) {
            log.error("校验数据接口sql异常：" + e.getMessage());
            return e.getMessage();
        }
    }
}
