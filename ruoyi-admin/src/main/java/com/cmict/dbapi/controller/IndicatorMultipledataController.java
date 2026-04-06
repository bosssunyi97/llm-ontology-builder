package com.cmict.dbapi.controller;//package com.cmict.dbapi.controller;
//
//import com.cmict.frame.container.annotation.permission.Logic;
//import com.cmict.frame.container.annotation.permission.NeedPermissions;
//import com.cmict.frame.core.model.HttpResult;
//import com.cmict.frame.core.model.PrimaryKey;
//import com.cmict.frame.core.model.PrimaryKeyList;
//import com.cmict.dbapi.constant.DbApiPermissionCode;
//import com.cmict.dbapi.entity.IndicatorMultipledata;
//import com.cmict.dbapi.model.ao.IndicatorMultipledataParam;
//import com.cmict.dbapi.model.dto.IndicatorMultipledataAddDTO;
//import com.cmict.dbapi.model.dto.IndicatorMultipledataUpdateDTO;
//import com.cmict.dbapi.service.IIndicatorMultipledataService;
//import com.cmict.frame.mybatisplus.controller.BaseController;
//import com.cmict.frame.mybatisplus.model.PageData;
//import com.cmict.frame.mybatisplus.model.PageParam;
//import io.swagger.annotations.Api;
//import io.swagger.annotations.ApiOperation;
//import org.springframework.beans.factory.annotation.Autowired;
//import org.springframework.web.bind.annotation.*;
//
//import jakarta.validation.Valid;
//import java.util.List;
//import java.util.stream.Collectors;
//
///**
// * 人工录入多行指标数据 控制器
// *
// * @author lingma
// * @version 2025/12/17
// * @since 2025/12/17
// */
//@Tag(name = "人工录入多行指标数据管理")
//@RestController
//@RequestMapping("/indicator-multipledata")
//public class IndicatorMultipledataController extends BaseController {
//
//    @Autowired
//    private IIndicatorMultipledataService iIndicatorMultipledataService;
//
//    @Operation(summary = "分页查询人工录入多行指标数据")
//    @GetMapping("/page")
//    @NeedPermissions(value = {DbApiPermissionCode.DbApi.DBAPI_API}, logic = Logic.ANY)
//    public HttpResult<PageData<IndicatorMultipledata>> pageIndicatorMultipledata(
//            @Valid PageParam cond,
//            @Valid IndicatorMultipledataParam param) {
//        return convertPage(iIndicatorMultipledataService.pageIndicatorMultipledata(cond, param));
//    }
//
//    @Operation(summary = "查询人工录入多行指标数据详情")
//    @GetMapping("/detail")
//    public HttpResult<IndicatorMultipledata> getIndicatorMultipledataDetail(@Valid PrimaryKey key) {
//        IndicatorMultipledata detail = iIndicatorMultipledataService.getIndicatorMultipledataDetail(Long.valueOf(key.getId()));
//        return HttpResult.success(detail);
//    }
//
//    @Operation(summary = "添加人工录入多行指标数据")
//    @PostMapping("/add")
//    public HttpResult<Boolean> addIndicatorMultipledata(@Valid @RequestBody IndicatorMultipledataAddDTO dto) {
//        return convertBoolean(iIndicatorMultipledataService.addIndicatorMultipledata(dto), "添加人工录入多行指标数据失败");
//    }
//
//    @Operation(summary = "更新人工录入多行指标数据")
//    @PostMapping("/update")
//    public HttpResult<Boolean> updateIndicatorMultipledata(@Valid @RequestBody IndicatorMultipledataUpdateDTO dto) {
//        return convertBoolean(iIndicatorMultipledataService.updateIndicatorMultipledata(dto), "更新人工录入多行指标数据失败");
//    }
//
//    @Operation(summary = "删除人工录入多行指标数据")
//    @PostMapping("/delete")
//    public HttpResult<Boolean> deleteIndicatorMultipledata(@Valid @RequestBody PrimaryKeyList keyList) {
//        List<Long> idList = keyList.getIdList().stream().map(Long::valueOf).collect(Collectors.toList());
//        return convertBoolean(iIndicatorMultipledataService.deleteIndicatorMultipledata(idList), "删除人工录入多行指标数据失败");
//    }
//}