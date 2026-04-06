package com.cmict.dbapi.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 用户令牌关联 实体类
 *
 * @author wangzh
 * @version 2023/8/24
 * @since 2023/8/24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_user_key")
public class UserKey extends Model<UserKey> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     *
     * @param userKey
     * @param userId
     */
    public void createDefaultInfo(String userId, String userKey) {
        this.userId = userId;
        this.userKey = userKey;
    }

    @Schema(description = "用户ID")
    private String userId;

    @Schema(description = "令牌")
    private String userKey;

}
