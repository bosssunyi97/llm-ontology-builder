package com.cmict.dbapi.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.cmict.dbapi.entity.UserKey;

/**
 * 用户接口关联 服务类
 *
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
public interface IUserKeyService extends IService<UserKey> {

    /**
     * 获取用户接口列表
     *
     * @param userId
     * @return
     */
    String getUserKey(String userId);
    Boolean createUserKey(String userId);
    Boolean updateUserKey(String userId);
    String getUserId(String UserKey);
}
