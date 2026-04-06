package com.cmict.dbapi.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.entity.IndicatorMultipledata;
import com.cmict.dbapi.mapper.IndicatorMultipledataMapper;
import com.cmict.dbapi.model.ao.IndicatorMultipledataParam;
import com.cmict.dbapi.service.IIndicatorMultipledataService;
import com.cmict.frame.mybatisplus.model.PageParam;
import org.springframework.stereotype.Service;

/**
 * 人工录入多行指标数据 服务实现类
 *
 * @author liuzenglu
 * @version 2025/12/17
 * @since 2025/12/17
 */
@Service
public class IndicatorMultipledataServiceImpl extends ServiceImpl<IndicatorMultipledataMapper, IndicatorMultipledata> implements IIndicatorMultipledataService {

    @Override
    public Page<IndicatorMultipledata> pageIndicatorMultipledata(PageParam cond, IndicatorMultipledataParam param) {
        Page<IndicatorMultipledata> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        LambdaQueryWrapper<IndicatorMultipledata> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ObjectUtil.isNotNull(param.getIndicatorDatabindingId()), IndicatorMultipledata::getIndicatorDatabindingId, param.getIndicatorDatabindingId())
                .like(ObjectUtil.isNotNull(param.getIndicatorWd()), IndicatorMultipledata::getIndicatorWd, param.getIndicatorWd())
                .ge(ObjectUtil.isNotNull(param.getCreatedStartTime()), IndicatorMultipledata::getCreatedTime, param.getCreatedStartTime())
                .le(ObjectUtil.isNotNull(param.getCreatedEndTime()), IndicatorMultipledata::getCreatedTime, param.getCreatedEndTime())
                .eq(IndicatorMultipledata::getDeleted, 0)
                .orderByDesc(IndicatorMultipledata::getCreatedTime);
        return page(page, wrapper);
    }

    @Override
    public IndicatorMultipledata getIndicatorMultipledataDetail(Long id) {
        LambdaQueryWrapper<IndicatorMultipledata> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(IndicatorMultipledata::getId, id)
                .eq(IndicatorMultipledata::getDeleted, 0);
        return getOne(wrapper);
    }
//
//    @Transactional(rollbackFor = Exception.class)
//    @Override
//    public boolean addIndicatorMultipledata(IndicatorMultipledataAddDTO dto) {
//        IndicatorMultipledata indicatorMultipledata = BeanUtil.copyProperties(dto, IndicatorMultipledata.class);
//        indicatorMultipledata.createDefaultInfo();
//        // 设置创建人信息
//        indicatorMultipledata.setCreatorId(AuthInfoUtil.getUserId());
//        indicatorMultipledata.setCreator(AuthInfoUtil.getNickName());
//        indicatorMultipledata.setTenantId(AuthInfoUtil.getTenantId());
//        return save(indicatorMultipledata);
//    }
//
//    @Transactional(rollbackFor = Exception.class)
//    @Override
//    public boolean updateIndicatorMultipledata(IndicatorMultipledataUpdateDTO dto) {
//        IndicatorMultipledata indicatorMultipledata = BeanUtil.copyProperties(dto, IndicatorMultipledata.class);
//        IndicatorMultipledata existing = getById(dto.getId());
//        if (existing == null || ObjectUtil.equal(existing.getDeleted(), 1)) {
//            throw new ParamErrorException("人工录入多行指标数据不存在或已被删除");
//        }
//        // 设置更新人信息
//        indicatorMultipledata.setModifierId(AuthInfoUtil.getUserId());
//        indicatorMultipledata.setModifier(AuthInfoUtil.getNickName());
//        indicatorMultipledata.setUpdatedTime(new Date());
//        return updateById(indicatorMultipledata);
//    }
//
//    @Transactional(rollbackFor = Exception.class)
//    @Override
//    public boolean deleteIndicatorMultipledata(List<Long> idList) {
//        List<IndicatorMultipledata> list = listByIds(idList);
//        if (ObjectUtil.isEmpty(list)) {
//            return false;
//        }
//
//        // 批量逻辑删除
//        list.forEach(item -> {
//            item.setDeleted(1);
//            item.setModifierId(AuthInfoUtil.getUserId());
//            item.setModifier(AuthInfoUtil.getNickName());
//            item.setUpdatedTime(new Date());
//        });
//        return updateBatchById(list);
//    }
}