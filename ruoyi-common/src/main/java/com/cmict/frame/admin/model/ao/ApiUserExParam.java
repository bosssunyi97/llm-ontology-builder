package com.cmict.frame.admin.model.ao;

import java.io.Serializable;
import java.util.List;

/**
 * 接口用户扩展查询参数（迁移适配）。
 */
public class ApiUserExParam implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<Long> userIds;
    private String nickName;
    private String userAccount;

    public List<Long> getUserIds() {
        return userIds;
    }

    public void setUserIds(List<Long> userIds) {
        this.userIds = userIds;
    }

    public String getNickName() {
        return nickName;
    }

    public void setNickName(String nickName) {
        this.nickName = nickName;
    }

    public String getUserAccount() {
        return userAccount;
    }

    public void setUserAccount(String userAccount) {
        this.userAccount = userAccount;
    }
}
