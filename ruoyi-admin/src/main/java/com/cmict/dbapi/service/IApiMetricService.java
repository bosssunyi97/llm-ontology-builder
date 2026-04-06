package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.ApiMetric;
import com.cmict.dbapi.model.dto.ApiMetricAddDTO;
import com.cmict.dbapi.model.dto.ApiMetricUpdateDTO;
import com.cmict.dbapi.model.vo.ApiMetricVO;

import java.util.List;

/**
 * 指标服务接口
 *
 * @author system
 * @since 2025-12-16
 */
public interface IApiMetricService extends IService<ApiMetric> {

    /**
     * 新增指标
     *
     * @param dto 新增指标DTO
     * @return 是否成功
     * @throws Exception 异常
     */
    boolean addMetric(ApiMetricAddDTO dto) throws Exception;

    /**
     * 更新指标
     *
     * @param dto 更新指标DTO
     * @return 是否成功
     * @throws Exception 异常
     */
    boolean updateMetric(ApiMetricUpdateDTO dto) throws Exception;

    /**
     * 获取指标详情
     *
     * @param id 指标ID
     * @return 指标VO
     */
    ApiMetricVO getMetricDetail(Long id);

    /**
     * 分页查询指标列表
     *
     * @param page 分页参数
     * @param catalogId 所属主题ID
     * @param metricName 指标名称
     * @param metricCode 指标编码
     * @param dataSource 指标数据来源
     * @param metricType 指标类型
     * @param startTime 开始时间
     * @param endTime 结束时间
     * @return 分页结果
     */
    Page<ApiMetricVO> pageMetricList(Page<Object> page, Long catalogId, String metricName, 
                                   String metricCode, String dataSource, String metricType, String startTime, String endTime);

    /**
     * 删除指标
     *
     * @param idList 删除的指标ID列表
     * @return 是否成功
     */
    boolean deleteMetric(List<Long> idList);
}