package com.cmict.dbapi.controller;

import com.cmict.dbapi.constant.DbApiPermissionCode;
import com.cmict.dbapi.model.dto.*;
import com.cmict.dbapi.model.vo.ApiCatalogPageVO;
import com.cmict.dbapi.service.IApiCatalogService;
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
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Tag(name = "服务目录管理")
@RestController
@RequestMapping("/api-catalog")
public class ApiCatalogController extends BaseController {

    @Autowired
    private IApiCatalogService catalogService;


    @Operation(summary = "新建")
    @PostMapping("/add")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_CATALOG_MANAGE}, logic = Logic.ANY)
    public HttpResult addApiCatalog(@Valid @RequestBody ApiCatalogAddDTO dto) throws Exception {
        return convertBoolean(catalogService.addApiCatalog(dto), "新建服务目录失败");
    }

    @Operation(summary = "查询（树形结构）")
    @GetMapping("/tree")
    public HttpResult<List<ApiCatalogTreeDTO>> getCatalogTree() {
        return HttpResult.success(catalogService.getApiCatalogTree());
    }

    @Operation(summary = "修改")
    @PostMapping("/edit")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_CATALOG_MANAGE}, logic = Logic.ANY)
    public HttpResult editApiCatalog(@Valid @RequestBody ApiCatalogEditDTO dto) throws Exception {
        return convertBoolean(catalogService.editApiCatalog(dto), "修改服务目录失败");
    }

    @Operation(summary = "删除")
    @PostMapping("/delete")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_CATALOG_MANAGE}, logic = Logic.ANY)
    public HttpResult deleteApiCatalog(@Valid @RequestBody ApiCatalogIdListDTO keyList) throws Exception {
        return convertBoolean(catalogService.deleteApiCatalog(keyList.getIdList()), "删除服务目录失败");
    }
    @Operation(summary = "分页查询目录接口")
    @GetMapping("/page")
    public HttpResult<PageData<ApiCatalogPageVO>> pageCatalog(@Valid PageParam cond, ApiCatalogEditDTO dto) {
        return convertPage(catalogService.pageCatalog(cond, dto));
    }

    @Operation(summary = "调整目录排序")
    @PostMapping("/move")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_CATALOG_MANAGE}, logic = Logic.ANY)
    public HttpResult moveCatalog(@Valid @RequestBody ApiCatalogMoveDTO dto) throws Exception {
        return convertBoolean(catalogService.moveCatalog(dto.getId(), dto.getDirection()), "调整目录排序失败");
    }

}
