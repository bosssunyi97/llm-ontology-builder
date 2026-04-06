package com.cmict.frame.admin.model.vo;

import java.io.Serializable;

/**
 * 用户查询 VO（迁移适配）。
 */
public class SysUserQueryVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;
    private String nickName;

    public SysUserQueryVO() {
    }

    public SysUserQueryVO(Long id, String nickName) {
        this.id = id;
        this.nickName = nickName;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNickName() {
        return nickName;
    }

    public void setNickName(String nickName) {
        this.nickName = nickName;
    }
}
