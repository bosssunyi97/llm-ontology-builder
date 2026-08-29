package com.cmict.dbapi.controller;

import com.cmict.dbapi.constant.DbApiPermissionCode;
import com.cmict.dbapi.model.ao.DataSourceObjectDetailParam;
import com.cmict.dbapi.model.ao.DataSourceObjectPageParam;
import com.cmict.dbapi.model.dto.DataSourceObjectPropertyUpdateDTO;
import com.cmict.dbapi.model.dto.DataSourceObjectScanDTO;
import com.cmict.dbapi.model.dto.DataSourceObjectUpdateDTO;
import com.cmict.dbapi.model.vo.AsyncTaskStartVO;
import com.cmict.dbapi.model.vo.DataSourceObjectDetailVO;
import com.cmict.dbapi.model.vo.DataSourceObjectPageVO;
import com.cmict.dbapi.model.vo.DataSourceObjectScanResultVO;
import com.cmict.dbapi.model.vo.DataSourcePreviewVO;
import com.cmict.dbapi.model.vo.TaskProgressVO;
import com.cmict.dbapi.service.IDataSourceObjectService;
import com.cmict.frame.container.annotation.permission.Logic;
import com.cmict.frame.container.annotation.permission.NeedPermissions;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.frame.mybatisplus.model.PageData;
import com.cmict.frame.mybatisplus.model.PageParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据源对象管理
 */
@Tag(name = "数据源对象管理")
@RestController
@RequestMapping("/datasource/object")
public class DataSourceObjectController extends BaseController {

    @Autowired
    private IDataSourceObjectService dataSourceObjectService;

    @Operation(summary = "扫描数据源表结构")
    @PostMapping("/scan")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult<DataSourceObjectScanResultVO> scan(@Valid @RequestBody DataSourceObjectScanDTO dto) throws Exception {
        return HttpResult.success(dataSourceObjectService.scan(dto));
    }

    @Operation(summary = "异步扫描数据源表结构")
    @PostMapping("/scan/async")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult<AsyncTaskStartVO> scanAsync(@Valid @RequestBody DataSourceObjectScanDTO dto) {
        return HttpResult.success(dataSourceObjectService.startScanAsync(dto));
    }

    @Operation(summary = "预览连接上的库/模式与表（不落库）")
    @GetMapping("/preview")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE}, logic = Logic.ANY)
    public HttpResult<DataSourcePreviewVO> preview(@RequestParam("dsId") String dsId,
                                                   @RequestParam(value = "schemas", required = false) String schemas) {
        java.util.List<String> list = new java.util.ArrayList<>();
        if (schemas != null && !schemas.isBlank()) {
            for (String item : schemas.split(",")) {
                if (item != null && !item.isBlank()) {
                    list.add(item.trim());
                }
            }
        }
        return HttpResult.success(dataSourceObjectService.previewLive(dsId, list));
    }

    @Operation(summary = "已扫描对象清单（按库/模式分组用）")
    @GetMapping("/inventory")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE}, logic = Logic.ANY)
    public HttpResult<DataSourcePreviewVO> inventory(@RequestParam("dsId") String dsId) {
        return HttpResult.success(dataSourceObjectService.inventoryScanned(dsId));
    }

    @Operation(summary = "查询扫描任务进度")
    @GetMapping("/scan/progress")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE}, logic = Logic.ANY)
    public HttpResult<TaskProgressVO> scanProgress(@RequestParam("taskId") String taskId) {
        return HttpResult.success(dataSourceObjectService.getScanProgress(taskId));
    }

    @Operation(summary = "分页查询数据源对象")
    @GetMapping("/page")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE}, logic = Logic.ANY)
    public HttpResult<PageData<DataSourceObjectPageVO>> page(@Valid PageParam cond,
                                                             @Valid DataSourceObjectPageParam param) {
        return convertPage(dataSourceObjectService.pageObjects(cond, param));
    }

    @Operation(summary = "查询数据源对象详情")
    @GetMapping("/detail")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE}, logic = Logic.ANY)
    public HttpResult<DataSourceObjectDetailVO> detail(@Valid DataSourceObjectDetailParam param) {
        return HttpResult.success(dataSourceObjectService.getDetail(param.getId()));
    }

    @Operation(summary = "更新数据源对象基础信息")
    @PostMapping("/update")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult updateObject(@Valid @RequestBody DataSourceObjectUpdateDTO dto) {
        return convertBoolean(dataSourceObjectService.updateObject(dto), "更新数据源对象失败");
    }

    @Operation(summary = "更新数据源对象属性")
    @PostMapping("/property/update")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult updateProperty(@Valid @RequestBody DataSourceObjectPropertyUpdateDTO dto) {
        return convertBoolean(dataSourceObjectService.updateProperty(dto), "更新数据源对象属性失败");
    }

    @Operation(summary = "清空数据源扫描结果")
    @PostMapping("/clear")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult clearResults(@Valid @RequestBody DataSourceObjectScanDTO dto) {
        return convertBoolean(dataSourceObjectService.clearResults(dto.getDsId()), "清空扫描结果失败");
    }
}
