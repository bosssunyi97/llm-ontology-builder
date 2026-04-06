package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DataSourceEnum;
import com.cmict.dbapi.constant.MetricTypeEnum;
import com.cmict.dbapi.entity.*;
import com.cmict.dbapi.feign.AdminFeign;
import com.cmict.dbapi.mapper.*;
import com.cmict.dbapi.model.dto.ApiMetricAddDTO;
import com.cmict.dbapi.model.dto.ApiMetricUpdateDTO;
import com.cmict.dbapi.model.vo.ApiMetricVO;
import com.cmict.dbapi.service.IApiMetricService;
import com.cmict.frame.admin.model.vo.SysUserQueryVO;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.container.util.AuthInfoUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 指标服务实现类
 *
 * @author system
 * @since 2025-12-16
 */
@Slf4j
@Service
@Transactional
public class ApiMetricServiceImpl extends ServiceImpl<ApiMetricMapper, ApiMetric> implements IApiMetricService {

    @Autowired
    private IndicatorDatabindingMapper indicatorDatabindingMapper;
    @Autowired
    private DataApiMapper dataApiMapper;
    @Autowired
    private ApiParamMapper apiParamMapper;
    @Autowired
    private UserApiMapper userApiMapper;
    @Autowired
    private AdminFeign adminFeign;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addMetric(ApiMetricAddDTO dto) throws Exception {
        // 检查指标编码是否已存在
        LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ApiMetric::getMetricCode, dto.getMetricCode())
                .eq(ApiMetric::getDeleted, 0);
        ApiMetric existingMetric = getOne(wrapper);
        if (existingMetric != null) {
            throw new ParamErrorException("指标编码已存在");
        }

        // 检查同一主题下指标名称是否已存在
        if (dto.getCatalogId() != null) {
            LambdaQueryWrapper<ApiMetric> nameWrapper = new LambdaQueryWrapper<>();
            nameWrapper.eq(ApiMetric::getCatalogId, dto.getCatalogId())
                    .eq(ApiMetric::getMetricName, dto.getMetricName())
                    .eq(ApiMetric::getDeleted, 0);
            ApiMetric existingNameMetric = getOne(nameWrapper);
            if (existingNameMetric != null) {
                throw new ParamErrorException("同一主题下指标名称已存在");
            }
        }

        // 检查数据来源枚举值是否正确
        if (DataSourceEnum.getByCode(dto.getDataSource()) == null) {
            throw new ParamErrorException("指标数据来源类型错误");
        }

        // 检查指标类型枚举值是否正确
        if (MetricTypeEnum.getByCode(dto.getMetricType()) == null) {
            throw new ParamErrorException("指标类型错误");
        }

        // 转换DTO为Entity
        ApiMetric apiMetric = BeanUtil.copyProperties(dto, ApiMetric.class);
        
        // 设置默认值
        apiMetric.setDeleted(0);
        apiMetric.setCreateTime(new Date());
        apiMetric.setUpdateTime(new Date());
        
        // 设置创建人信息
        apiMetric.setCreatorId(AuthInfoUtil.getUserId());
        apiMetric.setTenantId(AuthInfoUtil.getTenantId());

        return save(apiMetric);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateMetric(ApiMetricUpdateDTO dto) throws Exception {
        // 检查指标是否存在
        ApiMetric existingMetric = getById(dto.getId());
        if (existingMetric == null || existingMetric.getDeleted() == 1) {
            throw new ParamErrorException("指标不存在或已被删除");
        }

        // 如果指标编码发生变化，检查新的指标编码是否已存在
        String newMetricCode = dto.getMetricCode();
        if (StrUtil.isNotBlank(newMetricCode) && !newMetricCode.equals(existingMetric.getMetricCode())) {
            LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(ApiMetric::getMetricCode, newMetricCode)
                    .eq(ApiMetric::getDeleted, 0)
                    .ne(ApiMetric::getId, dto.getId());
            ApiMetric duplicateMetric = getOne(wrapper);
            if (duplicateMetric != null) {
                throw new ParamErrorException("指标编码已存在");
            }
        }

        // 检查同一主题下指标名称是否重复
        Long catalogId = existingMetric.getCatalogId(); // 优先使用原主题ID
        if (dto.getCatalogId() != null) {
            catalogId = dto.getCatalogId(); // 如果更新了主题，使用新主题ID
        }
        
        String newMetricName = dto.getMetricName();
        if (catalogId != null && StrUtil.isNotBlank(newMetricName)) {
            // 如果指标名称发生变化才检查
            if (!newMetricName.equals(existingMetric.getMetricName())) {
                LambdaQueryWrapper<ApiMetric> nameWrapper = new LambdaQueryWrapper<>();
                nameWrapper.eq(ApiMetric::getCatalogId, catalogId)
                        .eq(ApiMetric::getMetricName, newMetricName)
                        .eq(ApiMetric::getDeleted, 0)
                        .ne(ApiMetric::getId, dto.getId());
                ApiMetric duplicateNameMetric = getOne(nameWrapper);
                if (duplicateNameMetric != null) {
                    throw new ParamErrorException("同一主题下指标名称已存在");
                }
            }
        }

        // 检查数据来源枚举值是否正确（如果传了值才检查）
        String newDataSource = dto.getDataSource();
        if (StrUtil.isNotBlank(newDataSource) && DataSourceEnum.getByCode(newDataSource) == null) {
            throw new ParamErrorException("指标数据来源类型错误");
        }

        // 检查指标类型枚举值是否正确（如果传了值才检查）
        String newMetricType = dto.getMetricType();
        if (StrUtil.isNotBlank(newMetricType) && MetricTypeEnum.getByCode(newMetricType) == null) {
            throw new ParamErrorException("指标类型错误");
        }

        // 更新字段：如果前端传了值就用传的值，没传就保持原值
        if (StrUtil.isNotBlank(newMetricCode)) {
            existingMetric.setMetricCode(newMetricCode);
        }
        if (ObjectUtil.isNotNull(dto.getCatalogId())) {
            existingMetric.setCatalogId(dto.getCatalogId());
        }
        if (StrUtil.isNotBlank(dto.getMetricName())) {
            existingMetric.setMetricName(dto.getMetricName());
        }
        if (StrUtil.isNotBlank(dto.getMetricDefinition())) {
            existingMetric.setMetricDefinition(dto.getMetricDefinition());
        }
        if (StrUtil.isNotBlank(dto.getMetricUnit())) {
            existingMetric.setMetricUnit(dto.getMetricUnit());
        }
        if (StrUtil.isNotBlank(newDataSource)) {
            existingMetric.setDataSource(newDataSource);
        }
        if (StrUtil.isNotBlank(newMetricType)) {
            existingMetric.setMetricType(newMetricType);
        }
        
        // 设置更新时间和修改人
        existingMetric.setUpdateTime(new Date());
        existingMetric.setModifierId(AuthInfoUtil.getUserId());

        return updateById(existingMetric);
    }

    @Override
    public ApiMetricVO getMetricDetail(Long id) {
        LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ApiMetric::getId, id)
                .eq(ApiMetric::getDeleted, 0);
        ApiMetric apiMetric = getOne(wrapper);
        
        if (apiMetric == null) {
            return null;
        }

        // 转换为VO
        ApiMetricVO vo = BeanUtil.copyProperties(apiMetric, ApiMetricVO.class);
        
        // 设置枚举名称
        vo.setDataSourceName(DataSourceEnum.getNameByCode(apiMetric.getDataSource()));
        vo.setMetricTypeName(MetricTypeEnum.getNameByCode(apiMetric.getMetricType()));

        try {
            // 根据创建人ID，查询创建人信息
            SysUserQueryVO sysUserQueryVO = adminFeign.queryUser(apiMetric.getCreatorId());
            // 根据创建人信息，设置VO的创建人名称
            vo.setCreator(sysUserQueryVO.getNickName());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        
        return vo;
    }

    @Override
    public Page<ApiMetricVO> pageMetricList(Page<Object> page, Long catalogId, String metricName, 
                                           String metricCode, String dataSource, String metricType, String startTime, String endTime) {
        LambdaQueryWrapper<ApiMetric> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ObjectUtil.isNotNull(catalogId), ApiMetric::getCatalogId, catalogId)
                .like(StrUtil.isNotBlank(metricName), ApiMetric::getMetricName, metricName)
                .like(StrUtil.isNotBlank(metricCode), ApiMetric::getMetricCode, metricCode)
                .eq(StrUtil.isNotBlank(dataSource), ApiMetric::getDataSource, dataSource)
                .eq(StrUtil.isNotBlank(metricType), ApiMetric::getMetricType, metricType)
                .ge(StrUtil.isNotBlank(startTime), ApiMetric::getCreateTime, parseDateTime(startTime))
                .le(StrUtil.isNotBlank(endTime), ApiMetric::getCreateTime, parseDateTime(endTime))
                .eq(ApiMetric::getDeleted, 0)
                .orderByDesc(ApiMetric::getCreateTime);

        Page<ApiMetric> metricPage = new Page<>(page.getCurrent(), page.getSize());
        Page<ApiMetric> resultPage = page(metricPage, wrapper);

        // 转换为VO
        Page<ApiMetricVO> voPage = new Page<>(resultPage.getCurrent(), resultPage.getSize(), resultPage.getTotal());
        List<ApiMetricVO> voList = resultPage.getRecords().stream().map(metric -> {
            ApiMetricVO vo = BeanUtil.copyProperties(metric, ApiMetricVO.class);
            // 设置枚举名称
            vo.setDataSourceName(DataSourceEnum.getNameByCode(metric.getDataSource()));
            vo.setMetricTypeName(MetricTypeEnum.getNameByCode(metric.getMetricType()));
            // 判断是否有指标数据绑定
            LambdaQueryWrapper<IndicatorDatabinding> bindingWrapper = new LambdaQueryWrapper<>();
            bindingWrapper.eq(IndicatorDatabinding::getMetricId, metric.getId());
            bindingWrapper.eq(IndicatorDatabinding::getDeleted, 0);
            vo.setHasIndicatorDataBinding(indicatorDatabindingMapper.selectCount(bindingWrapper) > 0);
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }

    /**
     * 解析日期时间字符串
     *
     * @param dateTimeStr 日期时间字符串
     * @return Date对象
     */
    private Date parseDateTime(String dateTimeStr) {
        if (StrUtil.isBlank(dateTimeStr)) {
            return null;
        }
        
        try {
            // 尝试多种日期格式
            SimpleDateFormat sdf1 = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
            SimpleDateFormat sdf2 = new SimpleDateFormat("yyyy-MM-dd");
            SimpleDateFormat sdf3 = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
            SimpleDateFormat sdf4 = new SimpleDateFormat("yyyy/MM/dd");
            
            // 按优先级尝试解析
            if (dateTimeStr.length() > 10) {
                // 包含时间部分
                try {
                    return sdf1.parse(dateTimeStr);
                } catch (ParseException e) {
                    return sdf3.parse(dateTimeStr);
                }
            } else {
                // 只有日期部分
                try {
                    return sdf2.parse(dateTimeStr);
                } catch (ParseException e) {
                    return sdf4.parse(dateTimeStr);
                }
            }
        } catch (ParseException e) {
            log.warn("日期时间格式解析失败: {}", dateTimeStr);
            return null;
        }
    }

    @Override
    public boolean deleteMetric(List<Long> idList) {
        // 查询是否有指标数据绑定，查询出Id列表
        LambdaQueryWrapper<IndicatorDatabinding> bindingWrapper = new LambdaQueryWrapper<>();
        bindingWrapper.in(IndicatorDatabinding::getMetricId, idList)
                .eq(IndicatorDatabinding::getDeleted, 0);
        List<IndicatorDatabinding> indicatorDatabindingList = indicatorDatabindingMapper.selectList(bindingWrapper);
        List<Long> indicatorDataBindingIds = indicatorDatabindingList.stream().map(IndicatorDatabinding::getId).collect(Collectors.toList());
        if (!indicatorDataBindingIds.isEmpty()) {
            // 查询是否有数据开放管理API，查询出Id列表
            List<String> apiCodes = indicatorDatabindingList.stream().map(IndicatorDatabinding::getDataApiCode).collect(Collectors.toList());
            LambdaQueryWrapper<DataApi> apiWrapper = new LambdaQueryWrapper<>();
            apiWrapper.select(DataApi::getId)
                    .in(DataApi::getApiCode, apiCodes)
                    .eq(DataApi::getDeleted, 0);
            List<DataApi> dataApiList = dataApiMapper.selectList(apiWrapper);
            List<Long> dataApiIds = dataApiList.stream().map(DataApi::getId).collect(Collectors.toList());

            // 如果有数据开放管理API：先删除API的入参表和用户API表，最后删除数据开放管理API
            if (!dataApiIds.isEmpty()) {
                LambdaQueryWrapper<ApiParam> paramWrapper = new LambdaQueryWrapper<>();
                paramWrapper.in(ApiParam::getApiId, dataApiIds)
                        .eq(ApiParam::getDeleted, 0);
                apiParamMapper.delete(paramWrapper);
                LambdaQueryWrapper<UserApi> userApiWrapper = new LambdaQueryWrapper<>();
                userApiWrapper.in(UserApi::getApiId, dataApiIds);
                userApiMapper.delete(userApiWrapper);
                // 删除数据开放管理API
                dataApiMapper.deleteBatchIds(dataApiIds);
            }
            // 删除指标数据绑定数据
            indicatorDatabindingMapper.deleteBatchIds(indicatorDataBindingIds);
        }

        // 删除指标定义数据
        return removeByIds(idList);
    }

}