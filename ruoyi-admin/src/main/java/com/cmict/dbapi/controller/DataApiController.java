package com.cmict.dbapi.controller;

import com.cmict.dbapi.constant.DbApiPermissionCode;
import com.cmict.dbapi.model.ao.DataApiParam;
import com.cmict.dbapi.model.dto.DataApiAddDTO;
import com.cmict.dbapi.model.dto.DataApiCheckSqlDTO;
import com.cmict.dbapi.model.dto.DataApiUpdateDTO;
import com.cmict.dbapi.model.vo.DataApiDetails;
import com.cmict.dbapi.model.vo.DataApiPageVO;
import com.cmict.dbapi.service.IDataApiService;
import com.cmict.frame.container.annotation.permission.Logic;
import com.cmict.frame.container.annotation.permission.NeedPermissions;
import com.cmict.frame.core.model.EnumItem;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.core.model.PrimaryKey;
import com.cmict.frame.core.model.PrimaryKeyList;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.frame.mybatisplus.model.PageData;
import com.cmict.frame.mybatisplus.model.PageParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wangzh
 * @version 2023/8/23
 * @since 2023/8/23
 */
@Tag(name = "接口管理")
@RestController
@RequestMapping("/api-info")
public class DataApiController extends BaseController {

    @Autowired
    private IDataApiService iDataApiService;

    @Operation(summary = "获取请求方式列表")
    @GetMapping("/request-method/list")
    public HttpResult<List<EnumItem<String, String>>> listRequestMethods() {
        return HttpResult.success(iDataApiService.listRequestMethods());
    }

    @Operation(summary = "获取返回结果类型列表")
    @GetMapping("/result-type/list")
    public HttpResult<List<EnumItem<String, String>>> listResultTypes() {
        return HttpResult.success(iDataApiService.listResultTypes());
    }

    @Operation(summary = "获取参数字段类型列表")
    @GetMapping("/param-field-type/list")
    public HttpResult<List<EnumItem<String, String>>> listParamFieldTypes() {
        return HttpResult.success(iDataApiService.listParamFieldTypes());
    }

    @Operation(summary = "获取返回结果字段类型列表")
    @GetMapping("/result-field-type/list")
    public HttpResult<List<EnumItem<String, String>>> listResultFieldTypes() {
        return HttpResult.success(iDataApiService.listResultFieldTypes());
    }

    @Operation(summary = "分页查询数据接口")
    @GetMapping("/page")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API}, logic = Logic.ANY)
    public HttpResult<PageData<DataApiPageVO>> pageDataApi(@Valid PageParam cond, @Valid DataApiParam param) {
        return convertPage(iDataApiService.pageDataApi(cond, param));
    }

    @Operation(summary = "查询数据接口详情")
    @GetMapping("/detail")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API}, logic = Logic.ANY)
    public HttpResult<DataApiDetails> getDataApiDetails(@Valid PrimaryKey key){
        return HttpResult.success(iDataApiService.getDataApiDetails(Long.parseLong(key.getId())));
    }

    @Operation(summary = "添加数据接口")
    @PostMapping("/add")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API_EDIT}, logic = Logic.ANY)
    public HttpResult addDataApi(@Valid @RequestBody DataApiAddDTO dto) throws Exception {
        return convertBoolean(iDataApiService.addDataApi(dto), "添加数据接口失败");
    }

    @Operation(summary = "更新数据接口")
    @PostMapping("/update")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API_EDIT}, logic = Logic.ANY)
    public HttpResult updateDataApi(@Valid @RequestBody DataApiUpdateDTO dto) throws Exception {
        return convertBoolean(iDataApiService.updateDataApi(dto), "更新数据接口失败");
    }

    @Operation(summary = "禁用数据接口")
    @PostMapping("/disable")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API_EDIT}, logic = Logic.ANY)
    public HttpResult disableDataApi(@Valid @RequestBody List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return HttpResult.error("请选择要禁用的数据接口");
        }
        List<String> stringIdList = idList.stream().map(id -> Long.toString(id)).collect(Collectors.toList());
        return convertBoolean(iDataApiService.disableDataApi(stringIdList, 1), "禁用数据接口失败");
    }

    @Operation(summary = "启用数据接口")
    @PostMapping("/enable")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API_EDIT}, logic = Logic.ANY)
    public HttpResult enableDataApi(@Valid @RequestBody List<Long> idList) {
        if (idList == null || idList.isEmpty()) {
            return HttpResult.error("请选择要启用的数据接口");
        }
        List<String> stringIdList = idList.stream().map(id -> Long.toString(id)).collect(Collectors.toList());
        return convertBoolean(iDataApiService.disableDataApi(stringIdList, 0), "启用数据接口失败");
    }

    @Operation(summary = "删除数据接口")
    @PostMapping("/delete")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API_EDIT}, logic = Logic.ANY)
    public HttpResult deleteDataApi(@Valid @RequestBody PrimaryKeyList keyList) {
        List<String> stringIdList = keyList.getIdList().stream().map(id -> Long.toString(id)).collect(Collectors.toList());
        return convertBoolean(iDataApiService.deleteDataApi(stringIdList), "删除数据接口失败");
    }

    @Operation(summary = "校验数据接口sql")
    @PostMapping("/check-sql")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API_EDIT}, logic = Logic.ANY)
    public HttpResult checkDataApiSql(@Valid @RequestBody DataApiCheckSqlDTO dto) throws Exception {
        iDataApiService.checkDataApiSql(dto);
        return HttpResult.success();
    }
}
