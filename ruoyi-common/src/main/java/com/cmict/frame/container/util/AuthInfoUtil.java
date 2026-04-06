package com.cmict.frame.container.util;

import com.cmict.common.utils.SecurityUtils;

/**
 * 迁移模块用户信息适配。
 */
public class AuthInfoUtil {

    public static Long getUserId() {
        return SecurityUtils.getUserId();
    }

    public static String getNickName() {
        try {
            String nick = SecurityUtils.getLoginUser().getUser().getNickName();
            return nick != null ? nick : SecurityUtils.getUsername();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * 若依开源版默认无租户，这里返回 0 作为占位。
     */
    public static Long getTenantId() {
        return 0L;
    }
}
