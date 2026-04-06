package com.cmict.dbapi.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.cmict.dbapi.constant.DbApiCache;
import com.cmict.dbapi.entity.UserKey;
import com.cmict.dbapi.mapper.UserKeyMapper;
import com.cmict.dbapi.service.IUserKeyService;
import com.cmict.frame.redis.annotation.RedisCached;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
@Slf4j
@Service
public class UserKeyServiceImpl extends ServiceImpl<UserKeyMapper, UserKey>
        implements IUserKeyService {


    // 生成时间戳+用户ID+随机数的组合键（示例：202503110945_12345_8f3a）
    public  String generateUserKey(String userId) {
        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"));
        String random = UUID.randomUUID().toString().substring(0, 4);
        return String.format("%s_%s_%s", timestamp, userId, random);
    }

    @RedisCached(name = DbApiCache.USER_KEY, key = "#userId", unless = "#result == null", expires = 24, timeUnit = TimeUnit.HOURS)
    @Override
    public String getUserKey(String userId) {
        LambdaQueryWrapper<UserKey> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserKey::getUserId, userId);
        UserKey userKey = getBaseMapper().selectOne(wrapper);
        return (userKey != null) ? userKey.getUserKey() : null;
    }

    @RedisCached(name = DbApiCache.USER_KEY, key = "#userId",
            unless = "#result == null", expires = 24, timeUnit = TimeUnit.HOURS)
    public Boolean createUserKey(String userId) {
        // 生成新Key
        String newKey = generateUserKey(userId);

        // 构建实体
        UserKey userKey = new UserKey()
                .setUserId(userId)
                .setUserKey(newKey);

        // 保存数据库
        return save(userKey);
    }

    @CacheEvict(value = DbApiCache.USER_KEY, key = "#userId")
    public Boolean updateUserKey(String userId) {
        // 生成新Key
        String newKey = generateUserKey(userId);

        // 构建更新条件
        LambdaUpdateWrapper<UserKey> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(UserKey::getUserId, userId)
                .set(UserKey::getUserKey, newKey);

        // 执行更新
        return update(wrapper);
    }

    @RedisCached(name = DbApiCache.USER_KEY, key = "#userId", unless = "#result == null", expires = 24, timeUnit = TimeUnit.HOURS)
    @Override
    public String getUserId(String userkey) {
        LambdaQueryWrapper<UserKey> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserKey::getUserKey, userkey);
        UserKey userKey = getBaseMapper().selectOne(wrapper);
        return (userKey != null) ? userKey.getUserId() : null;
    }
}
