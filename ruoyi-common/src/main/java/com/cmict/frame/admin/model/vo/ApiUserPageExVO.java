package com.cmict.frame.admin.model.vo;

import java.io.Serializable;

/**
 * 接口用户分页 VO（迁移适配）。
 */
public class ApiUserPageExVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;
    private String nickName;
    private String userAccount;
    private String orgNames;
    private String roleNames;
    private String postNames;
    private String phone;

    public ApiUserPageExVO() {
    }

    public ApiUserPageExVO(Long userId, String nickName, String userAccount, String orgNames, String roleNames, String postNames, String phone) {
        this.userId = userId;
        this.nickName = nickName;
        this.userAccount = userAccount;
        this.orgNames = orgNames;
        this.roleNames = roleNames;
        this.postNames = postNames;
        this.phone = phone;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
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

    public String getOrgNames() {
        return orgNames;
    }

    public void setOrgNames(String orgNames) {
        this.orgNames = orgNames;
    }

    public String getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(String roleNames) {
        this.roleNames = roleNames;
    }

    public String getPostNames() {
        return postNames;
    }

    public void setPostNames(String postNames) {
        this.postNames = postNames;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
