package com.cmict.dbapi.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.entity.DataApi;
import com.cmict.dbapi.entity.UserApi;
import com.cmict.dbapi.feign.AdminFeign;
import com.cmict.dbapi.mapper.UserApiMapper;
import com.cmict.dbapi.model.ao.ApiUserParam;
import com.cmict.dbapi.model.ao.UserApiParam;
import com.cmict.dbapi.model.dto.UserApiAddDTO;
import com.cmict.dbapi.model.vo.ApiUserPageVO;
import com.cmict.dbapi.model.vo.UserApiPageVO;
import com.cmict.dbapi.service.IDataApiService;
import com.cmict.dbapi.service.IUserApiService;
import com.cmict.frame.admin.model.ao.ApiUserExParam;
import com.cmict.frame.admin.model.vo.ApiUserPageExVO;
import com.cmict.frame.mybatisplus.model.PageParam;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
@Slf4j
@Service
public class UserApiServiceImpl extends ServiceImpl<UserApiMapper, UserApi>
        implements IUserApiService {

    @Autowired
    private IDataApiService iDataApiService;

    @Autowired
    private AdminFeign adminFeign;

   // @RedisCached(name = DbApiCache.USER_API, key = "#userId", unless = "#result == null", expires = 24, timeUnit = TimeUnit.HOURS)
    @Override
    public List<Long> getUserApiList(String userId) {
        List<Long> apiIds = new ArrayList<>();
        LambdaQueryWrapper<UserApi> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserApi::getUserId, userId);
        List<UserApi> userApiList = list(wrapper);

        LambdaQueryWrapper<DataApi> wrapper2 = new LambdaQueryWrapper<>();
        wrapper2.eq(DataApi::getCreatorId, userId);
        List<DataApi> dataApis = iDataApiService.list(wrapper2);

        if (CollUtil.isNotEmpty(userApiList)) {
            userApiList.forEach(userApi -> CollUtil.addIfAbsent(apiIds, userApi.getApiId()));
        }
        if (CollUtil.isNotEmpty(dataApis)) {
            dataApis.forEach(dataApi -> CollUtil.addIfAbsent(apiIds, dataApi.getId()));
        }
        return apiIds;
    }

    @Override
    public Page<UserApiPageVO> pageUserApi(PageParam cond, UserApiParam param) {
        Page<UserApiPageVO> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        List<UserApiPageVO> userApis = baseMapper.getUserApiList(page, param);
        page.setRecords(userApis);
        return page;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public boolean addUserApi(UserApiAddDTO dto) {
        // 查询该用户所有已经配置的权限
        LambdaQueryWrapper<UserApi> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserApi::getUserId, String.valueOf(dto.getUserId()));
        List<UserApi> list = list(wrapper);
        // 删除旧的数据
        if(!list.isEmpty()){
            if(!remove(wrapper)){
                log.info("删除旧的接口配置数据失败");
                return false;
            }
        }
        // 插入新的数据
        ArrayList<UserApi> userApis = new ArrayList<>();
        for (Long apiId : dto.getApiIds()) {
            UserApi userApi = new UserApi();
            userApi.setId(IdUtil.getSnowflakeNextId());
            userApi.setUserId(String.valueOf(dto.getUserId()));
            userApi.setApiId(apiId);
            userApis.add(userApi);
        }
        if(!saveBatch(userApis)){
            log.info("插入接口配置数据失败");
            return false;
        }
        return true;
    }

    @Override
    public Page<ApiUserPageVO> pageApiUser(PageParam cond, ApiUserParam param) {
        log.info("查询接口用户分页信息");
        Page<ApiUserPageVO> page = new Page<>(cond.getCurrentPage(), cond.getPageSize());
        List<Long> apiUserIds = baseMapper.getApiUserIdList(param);

        if(CollUtil.isEmpty(apiUserIds)){
            return page;
        }

        ApiUserExParam apiUserExParam = new ApiUserExParam();
        apiUserExParam.setUserIds(apiUserIds);
        apiUserExParam.setNickName(param.getNickName());
        apiUserExParam.setUserAccount(param.getUserAccount());
        //这里我需要通过fegin接口，调用admin的服务
        List<ApiUserPageExVO> apiUsers = adminFeign.pageApiUser(apiUserExParam);



        List<ApiUserPageVO> apiUserPageVOS = new ArrayList<>();
        for(ApiUserPageExVO apiUser : apiUsers){
            ApiUserPageVO apiUserPageVO = new ApiUserPageVO(String.valueOf(apiUser.getUserId()), apiUser.getNickName(), apiUser.getUserAccount(), apiUser.getOrgNames(), apiUser.getRoleNames(), apiUser.getPostNames(), apiUser.getPhone());
            apiUserPageVOS.add(apiUserPageVO);
        }

        page.setTotal(apiUserPageVOS.size());
        page.setPages(apiUserPageVOS.size() / cond.getPageSize() + 1);
        page.setRecords(apiUserPageVOS.stream().limit(cond.getPageSize() * cond.getCurrentPage()).skip((cond.getCurrentPage() - 1) * cond.getPageSize()).collect(Collectors.toList()));


        return page;
    }
}
