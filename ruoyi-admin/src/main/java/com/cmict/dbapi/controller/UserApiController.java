package com.cmict.dbapi.controller;

import com.cmict.dbapi.constant.DbApiPermissionCode;
import com.cmict.dbapi.model.ao.ApiUserParam;
import com.cmict.dbapi.model.ao.UserApiParam;
import com.cmict.dbapi.model.dto.UserApiAddDTO;
import com.cmict.dbapi.model.vo.ApiUserPageVO;
import com.cmict.dbapi.model.vo.UserApiPageVO;
import com.cmict.dbapi.service.IUserApiService;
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

/**
 * @author 吕胜广
 * @version 2025/3/13
 * @since 2025/3/13
 */
@Tag(name = "用户接口配置")
@RestController
@RequestMapping("/userapi")
public class UserApiController extends BaseController {

    @Autowired
    private IUserApiService iUserApiService;

    @Operation(summary = "分页查询配置数据接口")
    @GetMapping("/page")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API}, logic = Logic.ANY)
    public HttpResult<PageData<UserApiPageVO>> pageUserApi(@Valid PageParam cond, @Valid UserApiParam param) {
        return convertPage(iUserApiService.pageUserApi(cond, param));
    }

    @Operation(summary = "配置数据接口")
    @PostMapping("/config")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_USER_API}, logic = Logic.ANY)
    public HttpResult addUserApi(@Valid @RequestBody UserApiAddDTO dto) {
        return convertBoolean(iUserApiService.addUserApi(dto), "配置接口失败");
    }

    @Operation(summary = "分页查询配置某接口的用户")
    @GetMapping("/userpage")
    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API}, logic = Logic.ANY)
    public HttpResult<PageData<ApiUserPageVO>> pageApiUser(@Valid PageParam cond, @Valid ApiUserParam param) {
        return convertPage(iUserApiService.pageApiUser(cond, param));
    }

}
