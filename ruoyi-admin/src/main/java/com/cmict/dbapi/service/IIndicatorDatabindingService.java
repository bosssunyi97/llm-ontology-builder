package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.IndicatorDatabinding;
import com.cmict.dbapi.model.ao.IndicatorDatabindingParam;
import com.cmict.dbapi.model.dto.IndicatorDatabindingAddDTO;
import com.cmict.dbapi.model.vo.IndicatorDatabindingVO;
import com.cmict.dbapi.model.vo.MetricIndicatorDataApiDetailsVO;
import com.cmict.frame.mybatisplus.model.PageParam;

import java.util.List;

/**
 * 指标数据绑定 服务类
 *
 * @author liuzenglu
 * @version 2025/12/16
 * @since 2025/12/16
 */
public interface IIndicatorDatabindingService extends IService<IndicatorDatabinding> {

    /**
     * 分页查询指标数据绑定
     *
     * @param cond 分页参数
     * @param param 查询条件参数
     * @return 分页结果
     */
    Page<IndicatorDatabindingVO> pageIndicatorDatabinding(PageParam cond, IndicatorDatabindingParam param);

    /**
     * 根据ID查询指标数据绑定详情
     *
     * @param id 主键ID
     * @return 指标数据绑定详情
     */
    MetricIndicatorDataApiDetailsVO getIndicatorDatabindingDetail(Long id);

    /**
     * 添加指标数据绑定
     *
     * @param dto 指标数据绑定实体
     * @return 是否成功
     */
    boolean addIndicatorDatabinding(IndicatorDatabindingAddDTO dto) throws Exception;

    /**
     * 更新指标数据绑定
     *
     * @param dto 指标数据绑定实体
     * @return 是否成功
     */
    boolean updateIndicatorDatabinding(IndicatorDatabindingAddDTO dto) throws Exception;

    /**
     * 删除指标数据绑定
     *
     * @param idList 主键ID列表
     * @return 是否成功
     */
    boolean deleteIndicatorDatabinding(List<Long> idList);

//    /**
//     * 挂接指标数据绑定
//     *
//     * @param idList 主键ID列表
//     * @return 是否成功
//     */
//    boolean hookIndicatorDatabinding(List<Long> idList);
//
//    /**
//     * 取消挂接指标数据绑定
//     *
//     * @param idList 主键ID列表
//     * @return 是否成功
//     */
//    boolean unhookIndicatorDatabinding(List<Long> idList);
}