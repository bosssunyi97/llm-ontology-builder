package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.UserApi;
import com.cmict.dbapi.model.ao.ApiUserParam;
import com.cmict.dbapi.model.ao.UserApiParam;
import com.cmict.dbapi.model.dto.UserApiAddDTO;
import com.cmict.dbapi.model.vo.ApiUserPageVO;
import com.cmict.dbapi.model.vo.UserApiPageVO;
import com.cmict.frame.mybatisplus.model.PageParam;
import jakarta.validation.Valid;

import java.util.List;

/**
 * 用户接口关联 服务类
 *
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
public interface IUserApiService extends IService<UserApi> {

    /**
     * 获取用户接口列表
     *
     * @param userId
     * @return
     */
    List<Long> getUserApiList(String userId);

    /**
     * 获取用户配置接口列表
     *
     * @return
     */
    Page<UserApiPageVO> pageUserApi(@Valid PageParam cond, @Valid UserApiParam param);

    boolean addUserApi(@Valid UserApiAddDTO dto);

    Page<ApiUserPageVO> pageApiUser(@Valid PageParam cond, @Valid ApiUserParam param);
}
