package com.cmict.dbapi.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.map.MapUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.entity.ApiModule;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.mapper.ApiModuleMapper;
import com.cmict.dbapi.mapper.DataApiMapper;
import com.cmict.dbapi.model.ao.ApiModuleParam;
import com.cmict.dbapi.model.dto.ApiModuleAddDTO;
import com.cmict.dbapi.model.dto.ApiModuleUpdateDTO;
import com.cmict.dbapi.model.vo.ApiCountVO;
import com.cmict.dbapi.model.vo.ApiModuleBaseVO;
import com.cmict.dbapi.model.vo.ApiModulePageVO;
import com.cmict.dbapi.service.IApiModuleService;
import com.cmict.frame.container.exception.ParamErrorException;
import com.cmict.frame.mybatisplus.model.PageParam;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Slf4j
@Service
public class ApiModuleServiceImpl extends ServiceImpl<ApiModuleMapper, ApiModule> implements IApiModuleService {

    @Resource
    private DataApiMapper dataApiMapper;

    @Override
    public List<ApiModuleBaseVO> listApiModules(ApiModuleParam param) {
        LambdaQueryWrapper<ApiModule> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(param.getModuleName()), ApiModule::getModuleName, param.getModuleName())
                .orderByAsc(ApiModule::getModuleName);
        List<ApiModule> moduleList = list(wrapper);
        return BeanUtil.copyToList(moduleList, ApiModuleBaseVO.class);
    }

    @Override
    public Page<ApiModulePageVO> pageApiModules(PageParam cond, ApiModuleParam param) {
        Page<ApiModule> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        LambdaQueryWrapper<ApiModule> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StrUtil.isNotBlank(param.getModuleName()), ApiModule::getModuleName, param.getModuleName())
                .orderBy(true, ObjectUtil.equal(1, cond.getAscFlag()), ApiModule::getCreateTime);
        page(page, wrapper);
        Page<ApiModulePageVO> result = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (CollUtil.isNotEmpty(page.getRecords())) {
            List<ApiModulePageVO> voList = new ArrayList<>();
            List<String> moduleIds = new ArrayList<>();
            page.getRecords().forEach(apiModule -> {
                CollUtil.addIfAbsent(moduleIds, apiModule.getId());
                ApiModulePageVO vo = BeanUtil.copyProperties(apiModule, ApiModulePageVO.class);
                voList.add(vo);
            });
            // 查询接口数量
            List<ApiCountVO> countList = dataApiMapper.countApi(moduleIds);
            if (CollUtil.isNotEmpty(countList)) {
                Map<String, Integer> countMap = MapUtil.newHashMap(moduleIds.size());
                Map<String, Integer> enabledCountMap = MapUtil.newHashMap(moduleIds.size());
                countList.forEach(apiCount -> {
                    if (apiCount.getApiCount() != null) {
                        countMap.merge(apiCount.getModuleId(), apiCount.getApiCount(), (a, b) -> a + b);
                        if (ObjectUtil.equal(0, apiCount.getDisabled())) {
                            enabledCountMap.put(apiCount.getModuleId(), apiCount.getApiCount());
                        }
                    }
                });
                voList.forEach(vo -> vo.setApiCount(countMap.getOrDefault(vo.getId(), 0))
                        .setEnabledCount(enabledCountMap.getOrDefault(vo.getId(), 0)));
            }
            result.setRecords(voList);
        }
        return result;
    }

    @Override
    public ApiModulePageVO getApiModuleDetails(String id) throws Exception {
        ApiModule apiModule = getById(id);
        if (apiModule == null) {
            throw new ParamErrorException("接口模块不存在");
        }
        return BeanUtil.copyProperties(apiModule, ApiModulePageVO.class);
    }

    @Override
    public boolean addApiModule(ApiModuleAddDTO dto) throws Exception {
        checkModuleName(dto.getModuleName());
        ApiModule apiModule = BeanUtil.copyProperties(dto, ApiModule.class);
        apiModule.createDefaultInfo();
        return save(apiModule);
    }

    @Override
    public boolean updateApiModule(ApiModuleUpdateDTO dto) throws Exception {
        ApiModule apiModule = getById(dto.getId());
        if (apiModule == null) {
            throw new ParamErrorException("接口模块不存在");
        }
        if (!StrUtil.equalsIgnoreCase(dto.getModuleName(), apiModule.getModuleName())) {
            checkModuleName(dto.getModuleName());
        }
        ApiModule param = BeanUtil.copyProperties(dto, ApiModule.class);
        return updateById(param);
    }

    @Override
    public boolean deleteApiModule(List<String> idList) throws Exception {
        if (0 < dataApiMapper.selectCount(new LambdaQueryWrapper<DataApi>().in(DataApi::getModuleId, idList))) {
            throw new ParamErrorException("待删除模块的接口数量大于0，无法删除");
        }
        return removeBatchByIds(idList);
    }

    /**
     * 校验模块名称唯一性
     *
     * @param moduleName
     * @throws Exception
     */
    private void checkModuleName(String moduleName) throws Exception {
        if (0 < count(new LambdaQueryWrapper<ApiModule>().eq(ApiModule::getModuleName, moduleName))) {
            throw new ParamErrorException("接口模块" + moduleName + "已存在");
        }
    }
}
