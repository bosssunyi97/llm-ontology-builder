package com.cmict.dbapi.controller;

import com.cmict.dbapi.model.ao.IndicatorDatabindingParam;
import com.cmict.dbapi.model.dto.IndicatorDatabindingAddDTO;
import com.cmict.dbapi.model.vo.IndicatorDatabindingVO;
import com.cmict.dbapi.model.vo.MetricIndicatorDataApiDetailsVO;
import com.cmict.dbapi.service.IIndicatorDatabindingService;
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
 * 指标数据绑定 控制器
 *
 * @author liuzenglu
 * @version 2025/12/16
 * @since 2025/12/16
 */
@Tag(name = "指标数据绑定管理")
@RestController
@RequestMapping("/indicator-databinding")
public class IndicatorDatabindingController extends BaseController {

    @Autowired
    private IIndicatorDatabindingService iIndicatorDatabindingService;

    /**
     * 分页查询指标定义数据，然后再关联指标数据绑定表
     * @param cond
     * @param param
     * @return
     */
    @Operation(summary = "分页查询指标数据绑定")
    @GetMapping("/page")
    public HttpResult<PageData<IndicatorDatabindingVO>> pageIndicatorDatabinding(
            @Valid PageParam cond,
            @Valid IndicatorDatabindingParam param) {
        return convertPage(iIndicatorDatabindingService.pageIndicatorDatabinding(cond, param));
    }

    @Operation(summary = "查询指标数据绑定详情")
    @GetMapping("/detail")
    public HttpResult<MetricIndicatorDataApiDetailsVO> getIndicatorDatabindingDetail(@Valid PrimaryKey key){
        MetricIndicatorDataApiDetailsVO detail = iIndicatorDatabindingService.getIndicatorDatabindingDetail(Long.valueOf(key.getId()));
        return HttpResult.success(detail);
    }

    @Operation(summary = "添加指标数据绑定")
    @PostMapping("/add")
    public HttpResult<Boolean> addIndicatorDatabinding(@Valid @RequestBody IndicatorDatabindingAddDTO dto) throws Exception{
        return convertBoolean(iIndicatorDatabindingService.addIndicatorDatabinding(dto), "添加指标数据绑定失败");
    }

    @Operation(summary = "更新指标数据绑定")
    @PostMapping("/update")
    public HttpResult<Boolean> updateIndicatorDatabinding(@Valid @RequestBody IndicatorDatabindingAddDTO dto) throws Exception{
        return convertBoolean(iIndicatorDatabindingService.updateIndicatorDatabinding(dto), "更新指标数据绑定失败");
    }

    @Operation(summary = "删除指标数据绑定")
    @PostMapping("/delete")
    public HttpResult<Boolean> deleteIndicatorDatabinding(@Valid @RequestBody PrimaryKeyList keyList) {
        List<Long> idList = keyList.getIdList().stream().collect(Collectors.toList());
        return convertBoolean(iIndicatorDatabindingService.deleteIndicatorDatabinding(idList), "删除指标数据绑定失败");
    }

//    @Operation(summary = "挂接指标数据绑定")
//    @PostMapping("/hook")
//    public HttpResult<Boolean> hookIndicatorDatabinding(@Valid @RequestBody PrimaryKeyList keyList) {
//        List<Long> idList = keyList.getIdList().stream().map(Long::valueOf).collect(Collectors.toList());
//        return convertBoolean(iIndicatorDatabindingService.hookIndicatorDatabinding(idList), "挂接指标数据绑定失败");
//    }
//
//    @Operation(summary = "取消挂接指标数据绑定")
//    @PostMapping("/unhook")
//    public HttpResult<Boolean> unhookIndicatorDatabinding(@Valid @RequestBody PrimaryKeyList keyList) {
//        List<Long> idList = keyList.getIdList().stream().map(Long::valueOf).collect(Collectors.toList());
//        return convertBoolean(iIndicatorDatabindingService.unhookIndicatorDatabinding(idList), "取消挂接指标数据绑定失败");
//    }
}