package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.IndicatorMultipledata;
import com.cmict.dbapi.model.ao.IndicatorMultipledataParam;
import com.cmict.frame.mybatisplus.model.PageParam;

/**
 * 人工录入多行指标数据 服务类
 *
 * @author liuzenglu
 * @version 2025/12/17
 * @since 2025/12/17
 */
public interface IIndicatorMultipledataService extends IService<IndicatorMultipledata> {

    /**
     * 分页查询人工录入多行指标数据
     *
     * @param cond 分页参数
     * @param param 查询条件参数
     * @return 分页结果
     */
    Page<IndicatorMultipledata> pageIndicatorMultipledata(PageParam cond, IndicatorMultipledataParam param);

    /**
     * 根据ID查询人工录入多行指标数据详情
     *
     * @param id 主键ID
     * @return 人工录入多行指标数据详情
     */
    IndicatorMultipledata getIndicatorMultipledataDetail(Long id);

//    /**
//     * 添加人工录入多行指标数据
//     *
//     * @param dto 人工录入多行指标数据实体
//     * @return 是否成功
//     */
//    boolean addIndicatorMultipledata(IndicatorMultipledataAddDTO dto);
//
//    /**
//     * 更新人工录入多行指标数据
//     *
//     * @param dto 人工录入多行指标数据实体
//     * @return 是否成功
//     */
//    boolean updateIndicatorMultipledata(IndicatorMultipledataUpdateDTO dto);
//
//    /**
//     * 删除人工录入多行指标数据
//     *
//     * @param idList 主键ID列表
//     * @return 是否成功
//     */
//    boolean deleteIndicatorMultipledata(List<Long> idList);
}