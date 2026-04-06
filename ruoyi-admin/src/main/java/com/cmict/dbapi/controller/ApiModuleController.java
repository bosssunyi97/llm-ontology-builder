package com.cmict.dbapi.controller;

import com.cmict.dbapi.constant.DbApiPermissionCode;
import com.cmict.dbapi.model.ao.ApiModuleParam;
import com.cmict.dbapi.model.dto.ApiModuleAddDTO;
import com.cmict.dbapi.model.dto.ApiModuleUpdateDTO;
import com.cmict.dbapi.model.vo.ApiModuleBaseVO;
import com.cmict.dbapi.model.vo.ApiModulePageVO;
import com.cmict.dbapi.service.IApiModuleService;
import com.cmict.frame.container.annotation.permission.Logic;
import com.cmict.frame.container.annotation.permission.NeedPermissions;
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
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Tag(name = "接口模块管理")
@RestController
@RequestMapping("/api-module")
public class ApiModuleController extends BaseController {

    @Autowired
    private IApiModuleService iApiModuleService;

    @Operation(summary = "获取接口模块列表")
    @GetMapping("/list")
    public HttpResult<List<ApiModuleBaseVO>> listApiModules(@Valid ApiModuleParam param) {
        return HttpResult.success(iApiModuleService.listApiModules(param));
    }

    @Operation(summary = "分页查询接口模块")
    @GetMapping("/page")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_MODULE}, logic = Logic.ANY)
    public HttpResult<PageData<ApiModulePageVO>> pageApiModules(@Valid PageParam cond, ApiModuleParam param) {
        return convertPage(iApiModuleService.pageApiModules(cond, param));
    }

    @Operation(summary = "查询接口模块详情")
    @GetMapping("/detail")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_MODULE}, logic = Logic.ANY)
    public HttpResult<ApiModulePageVO> getApiModuleDetails(@Valid PrimaryKey key) throws Exception {
        return HttpResult.success(iApiModuleService.getApiModuleDetails(key.getId()));
    }

    @Operation(summary = "添加接口模块")
    @PostMapping("/add")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_MODULE_EDIT}, logic = Logic.ANY)
    public HttpResult addApiModule(@Valid @RequestBody ApiModuleAddDTO dto) throws Exception {
        return convertBoolean(iApiModuleService.addApiModule(dto), "添加接口模块失败");
    }

    @Operation(summary = "更新接口模块")
    @PostMapping("/update")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_MODULE_EDIT}, logic = Logic.ANY)
    public HttpResult updateApiModule(@Valid @RequestBody ApiModuleUpdateDTO dto) throws Exception {
        return convertBoolean(iApiModuleService.updateApiModule(dto), "更新接口模块失败");
    }

    @Operation(summary = "删除接口模块")
    @PostMapping("/delete")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_MODULE_EDIT}, logic = Logic.ANY)
    public HttpResult deleteApiModule(@Valid @RequestBody PrimaryKeyList keyList) throws Exception {
        List<String> stringIdList = keyList.getIdList().stream().map(id -> Long.toString(id)).collect(Collectors.toList());
        return convertBoolean(iApiModuleService.deleteApiModule(stringIdList), "删除接口模块失败");
    }
}
