package com.cmict.dbapi.controller;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.cmict.dbapi.constant.DataSourceEnum;
import com.cmict.dbapi.constant.MetricTypeEnum;
import com.cmict.dbapi.model.ao.ApiMetricAddParam;
import com.cmict.dbapi.model.ao.ApiMetricUpdateParam;
import com.cmict.dbapi.model.dto.ApiMetricAddDTO;
import com.cmict.dbapi.model.dto.ApiMetricUpdateDTO;
import com.cmict.dbapi.model.vo.ApiMetricVO;
import com.cmict.dbapi.model.vo.EnumItemVO;
import com.cmict.dbapi.service.IApiMetricService;
import com.cmict.frame.core.model.HttpResult;
import com.cmict.frame.core.model.PrimaryKeyList;
import com.cmict.frame.mybatisplus.controller.BaseController;
import com.cmict.frame.mybatisplus.model.PageParam;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 指标管理控制器
 *
 * @author system
 * @since 2025-12-16
 */
@Tag(name = "指标管理")
@RestController
@Validated
@RequestMapping("/api/metric")
public class ApiMetricController extends BaseController {

    @Autowired
    private IApiMetricService apiMetricService;

    @Operation(summary = "新增指标")
    @PostMapping("/add")
//    @NeedPermissions(value = {"metric:add"}, logic = Logic.ANY)
//    @OperationLog(title = "指标管理", operationType = OperationType.ADD, content = "新增指标")
    public HttpResult addMetric(@Valid @RequestBody ApiMetricAddParam param) {
        try {
            // 转换AO为DTO
            ApiMetricAddDTO dto = BeanUtil.copyProperties(param, ApiMetricAddDTO.class);
            return convertBoolean(apiMetricService.addMetric(dto), "新增指标失败");
        } catch (Exception e) {
            return HttpResult.error("新增指标失败：" + e.getMessage());
        }
    }

    @Operation(summary = "更新指标")
    @PostMapping("/update")
//    @NeedPermissions(value = {"metric:update"}, logic = Logic.ANY)
//    @OperationLog(title = "指标管理", operationType = OperationType.UPDATE, content = "更新指标")
    public HttpResult updateMetric(@Valid @RequestBody ApiMetricUpdateParam param) {
        try {
            // 转换AO为DTO
            ApiMetricUpdateDTO dto = BeanUtil.copyProperties(param, ApiMetricUpdateDTO.class);
            return convertBoolean(apiMetricService.updateMetric(dto), "更新指标失败");
        } catch (Exception e) {
            return HttpResult.error("更新指标失败：" + e.getMessage());
        }
    }

    @Operation(summary = "获取指标详情")
    @GetMapping("/detail")
    public HttpResult<ApiMetricVO> getMetricDetail(@NotNull(message = "指标ID不能为空") @RequestParam("id") Long id) {
        ApiMetricVO result = apiMetricService.getMetricDetail(id);
        if (result == null) {
            return HttpResult.error("指标不存在");
        }
        return HttpResult.success(result);
    }

    @Operation(summary = "分页查询指标列表")
    @GetMapping("/page")
    public HttpResult pageMetricList(@Valid PageParam pageParam,
                                     @RequestParam(value = "catalogId", required = false) Long catalogId,
                                     @RequestParam(value = "metricName", required = false) String metricName,
                                     @RequestParam(value = "metricCode", required = false) String metricCode,
                                     @RequestParam(value = "dataSource", required = false) String dataSource,
                                     @RequestParam(value = "metricType", required = false) String metricType,
                                     @RequestParam(value = "startTime", required = false) String startTime,
                                     @RequestParam(value = "endTime", required = false) String endTime) {
        Page<Object> page = new Page<>(pageParam.getCurrentPage(), pageParam.getPageSize());
        return convertPage(apiMetricService.pageMetricList(page, catalogId, metricName, metricCode, dataSource, metricType, startTime, endTime));
    }

    @Operation(summary = "删除指标")
    @PostMapping("/delete")
//    @NeedPermissions(value = {"metric:delete"}, logic = Logic.ANY)
//    @OperationLog(title = "指标管理", operationType = OperationType.DELETE, content = "删除指标")
    public HttpResult deleteMetric(@Valid @RequestBody PrimaryKeyList keyList) {
        return convertBoolean(apiMetricService.deleteMetric(keyList.getIdList()), "删除指标失败");
    }

    @Operation(summary = "查询指标数据来源枚举")
    @GetMapping("/data-source-enums")
    public HttpResult<List<EnumItemVO>> getDataSourceEnums() {
        List<EnumItemVO> result = Arrays.stream(DataSourceEnum.values())
                .map(enumItem -> {
                    EnumItemVO vo = new EnumItemVO();
                    vo.setCode(enumItem.getCode());
                    vo.setName(enumItem.getName());
                    return vo;
                })
                .collect(Collectors.toList());
        return HttpResult.success(result);
    }

    @Operation(summary = "查询指标类型编码枚举")
    @GetMapping("/metric-type-enums")
    public HttpResult<List<EnumItemVO>> getMetricTypeEnums() {
        List<EnumItemVO> result = Arrays.stream(MetricTypeEnum.values())
                .map(enumItem -> {
                    EnumItemVO vo = new EnumItemVO();
                    vo.setCode(enumItem.getCode());
                    vo.setName(enumItem.getName());
                    return vo;
                })
                .collect(Collectors.toList());
        return HttpResult.success(result);
    }
}