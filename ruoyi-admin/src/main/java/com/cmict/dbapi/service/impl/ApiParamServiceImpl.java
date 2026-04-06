package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DbApiConst;
import com.cmict.dbapi.constant.ParamFieldTypeEnum;
import com.cmict.dbapi.constant.ResultTypeEnum;
import com.cmict.dbapi.entity.ApiParam;
import com.cmict.dbapi.mapper.ApiParamMapper;
import com.cmict.dbapi.model.dto.ApiParamDTO;
import com.cmict.dbapi.model.vo.ApiParamInfo;
import com.cmict.dbapi.service.IApiParamService;
import com.cmict.frame.container.exception.ParamErrorException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Slf4j
@Service
public class ApiParamServiceImpl extends ServiceImpl<ApiParamMapper, ApiParam> implements IApiParamService {

    @Override
    public List<ApiParam> checkApiParams(Long apiId, List<ApiParamDTO> dtoList) throws Exception {
        log.info("开始校验数据接口参数");
        List<ApiParam> paramList = new ArrayList<>();
        if(dtoList == null || dtoList.isEmpty()) {
            return paramList;
        }

        List<String> fieldList = new ArrayList<>();
        for (ApiParamDTO dto : dtoList) {
            if (DbApiConst.DEFAULT_PARAM_FIELDS.contains(dto.getParamField())) {
                // 不处理默认参数字段
                continue;
            }
            ParamFieldTypeEnum fieldType = ParamFieldTypeEnum.getEnum(dto.getFieldType());
            if (fieldType == null) {
                throw new ParamErrorException("参数字段" + dto.getParamField() + "类型错误");
            }
            if (fieldList.contains(dto.getParamField())) {
                throw new ParamErrorException("参数字段" + dto.getParamField() + "重复");
            }
//            switch (fieldType) {
//                case STRING:
//                case ARRAY_STRING:
//                case INT:
//                case ARRAY_INT:
//                    if (!NumberUtil.isInteger(dto.getMinSize())) {
//                        throw new ParamErrorException("参数字段" + dto.getParamField() + "最小值格式错误");
//                    }
//                    if (!NumberUtil.isInteger(dto.getMaxSize())) {
//                        throw new ParamErrorException("参数字段" + dto.getParamField() + "最大值格式错误");
//                    }
//                    break;
//                case LONG:
//                case ARRAY_LONG:
//                    if (!NumberUtil.isLong(dto.getMinSize())) {
//                        throw new ParamErrorException("参数字段" + dto.getParamField() + "最小值格式错误");
//                    }
//                    if (!NumberUtil.isLong(dto.getMaxSize())) {
//                        throw new ParamErrorException("参数字段" + dto.getParamField() + "最大值格式错误");
//                    }
//                    break;
//                case DOUBLE:
//                case ARRAY_DOUBLE:
//                    if (!NumberUtil.isDouble(dto.getMinSize())) {
//                        throw new ParamErrorException("参数字段" + dto.getParamField() + "最小值格式错误");
//                    }
//                    if (!NumberUtil.isDouble(dto.getMaxSize())) {
//                        throw new ParamErrorException("参数字段" + dto.getParamField() + "最大值格式错误");
//                    }
//                default:
//                    dto.setMinSize(null)
//                            .setMaxSize(null);
//                    break;
//            }
            fieldList.add(dto.getParamField());
            ApiParam apiParam = BeanUtil.copyProperties(dto, ApiParam.class);
            apiParam.createDefaultInfo(apiId);
            apiParam.setFieldType(fieldType.getType());
            paramList.add(apiParam);
        }
        return paramList;
    }

    @Override
    public boolean addApiParams(Long apiId, List<ApiParam> paramList, boolean clear) {
        // 删除旧数据
        if (clear) {
            remove(new LambdaQueryWrapper<ApiParam>().eq(ApiParam::getApiId, apiId));
        }
        // 添加新数据
        if (CollUtil.isNotEmpty(paramList)) {
            return saveBatch(paramList);
        }
        return true;
    }

    @Override
    public List<ApiParamInfo> getApiParams(Long apiId, ResultTypeEnum resultType) {
        List<ApiParamInfo> voList = new ArrayList<>();
        if (ResultTypeEnum.PAGE == resultType) {
            // 分页查询，添加默认分页参数
            voList.add(new ApiParamInfo()
                    .setId(0L)
                    .setApiId(apiId)
                    .setParamField(DbApiConst.CURRENT_PAGE_FIELD)
                    .setParamName("当前页")
                    .setFieldType(ParamFieldTypeEnum.LONG.getType())
                    .setRequired(0)
                    .setDefaultField(1));
            voList.add(new ApiParamInfo()
                    .setId(0L)
                    .setApiId(apiId)
                    .setParamField(DbApiConst.PAGE_SIZE_FIELD)
                    .setParamName("页大小")
                    .setFieldType(ParamFieldTypeEnum.LONG.getType())
                    .setRequired(0)
                    .setDefaultField(1));
        }
        LambdaQueryWrapper<ApiParam> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ApiParam::getApiId, apiId)
                .orderByAsc(ApiParam::getParamField);
        List<ApiParam> paramList = list(wrapper);
        if (CollUtil.isNotEmpty(paramList)) {
            paramList.forEach(apiParam ->
                    voList.add(BeanUtil.copyProperties(apiParam, ApiParamInfo.class).setDefaultField(0)));
        }
        return voList;
    }
}
