package com.cmict.dbapi.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.cmict.dbapi.constant.DbApiPermissionCode;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.entity.DataSource;
import com.cmict.dbapi.model.ao.DataSourceDetailsParam;
import com.cmict.dbapi.model.ao.DataSourceParam;
import com.cmict.dbapi.model.dto.DataSourceAddDTO;
import com.cmict.dbapi.model.dto.DataSourceConnectDto;
import com.cmict.dbapi.model.dto.DataSourceTestDTO;
import com.cmict.dbapi.model.dto.DataSourceUpdateDTO;
import com.cmict.dbapi.model.vo.DataSourceBaseVO;
import com.cmict.dbapi.model.vo.DataSourceDetails;
import com.cmict.dbapi.model.vo.DataSourcePageVO;
import com.cmict.dbapi.service.IDataApiService;
import com.cmict.dbapi.service.IDataSourceService;
import com.cmict.frame.container.annotation.permission.Logic;
import com.cmict.frame.container.annotation.permission.NeedPermissions;
import com.cmict.frame.core.model.EnumItem;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.core.model.PrimaryKeyList;
import com.cmict.frame.core.model.PrimaryStringList;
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
 * @version 2023/8/17
 * @since 2023/8/17
 */
@Tag(name = "数据源管理")
@RestController
@RequestMapping("/datasource")
public class DataSourceController extends BaseController {

    @Autowired
    private IDataSourceService iDataSourceService;
    @Autowired
    private IDataApiService iDataApiService;

    @Operation(summary = "获取数据库类型列表")
    @GetMapping("/db-type/list")
    @Deprecated
    public HttpResult<List<EnumItem<String, String>>> listDbTypes() {
        return HttpResult.success(iDataSourceService.listDbTypes());
    }

    @Operation(summary = "获取数据源列表")
    @GetMapping("/list")
    public HttpResult<List<DataSourceBaseVO>> listDataSource(@Valid DataSourceParam param) {
        return HttpResult.success(iDataSourceService.listDataSource(param));
    }

    @Operation(summary = "分页查询数据源")
    @GetMapping("/page")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE}, logic = Logic.ANY)
    public HttpResult<PageData<DataSourcePageVO>> pageDataSource(@Valid PageParam cond, @Valid DataSourceParam param) {
        return convertPage(iDataSourceService.pageDataSource(cond, param));
    }

    @Operation(summary = "查询数据源详情")
    @GetMapping("/detail")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult<DataSourceDetails> getDataSourceDetails(@Valid DataSourceDetailsParam param) throws Exception {
        return HttpResult.success(iDataSourceService.getDataSourceDetails(param.getId(), param.getEncrypt()));
    }

    @Operation(summary = "添加数据源")
    @PostMapping("/add")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult addDataSource(@Valid @RequestBody DataSourceAddDTO dto) throws Exception {
        return convertBoolean(iDataSourceService.addDataSource(dto), "添加数据源失败");
    }

    @Operation(summary = "更新数据源")
    @PostMapping("/update")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult updateDataSource(@Valid @RequestBody DataSourceUpdateDTO dto) throws Exception {
        return convertBoolean(iDataSourceService.updateDataSource(dto), "更新数据源失败");
    }

    @Operation(summary = "禁用数据源")
    @PostMapping("/disable")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult disableDataSource(@Valid @RequestBody PrimaryKeyList keyList) {
        List<String> stringIdList = keyList.getIdList().stream().map(id -> Long.toString(id)).collect(Collectors.toList());
        return convertBoolean(iDataSourceService.disableDataSource(stringIdList, 1), "禁用数据源失败");
    }

    @Operation(summary = "启用数据源")
    @PostMapping("/enable")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult enableDataSource(@Valid @RequestBody PrimaryKeyList keyList) {
        List<String> stringIdList = keyList.getIdList().stream().map(id -> Long.toString(id)).collect(Collectors.toList());
        return convertBoolean(iDataSourceService.disableDataSource(stringIdList, 0), "启用数据源失败");
    }

    @Operation(summary = "删除数据源")
    @PostMapping("/delete")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult deleteDataSource(@Valid @RequestBody PrimaryStringList keyList) {
        // 添加是否关联指标检测
        LambdaQueryWrapper<DataApi> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(DataApi::getDsId, keyList.getIdList());
        if (iDataApiService.list(queryWrapper).size() > 0) {
            return HttpResult.error("数据源已关联指标，请先解除关联");
        }

        List<String> stringIdList = keyList.getIdList();
        LambdaUpdateWrapper<DataSource> wrapper = new LambdaUpdateWrapper<>();
        wrapper.set(DataSource::getDeleted, true);
        wrapper.in(DataSource::getId, stringIdList);
        return convertBoolean(iDataSourceService.update(wrapper), "删除数据源失败");
    }

    @Operation(summary = "数据源测试连接")
    @PostMapping("/test")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult testDataSource(@Valid @RequestBody DataSourceTestDTO dto) throws Exception {
        return convertBoolean(iDataSourceService.testDataSource(dto), "连接数据源失败");
    }

    @Operation(summary = "数据源联通性测试")
    @PostMapping("/connection")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_DATASOURCE_EDIT}, logic = Logic.ANY)
    public HttpResult testDataSourceById(@Valid @RequestBody DataSourceConnectDto dto) throws Exception {
        return convertBoolean(iDataSourceService.connectDataSource(dto), "连接数据源失败");
    }
}
