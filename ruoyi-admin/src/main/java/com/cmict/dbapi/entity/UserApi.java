package com.cmict.dbapi.entity;

import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 用户接口关联 实体类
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
@TableName("t_user_api")
public class UserApi extends Model<UserApi> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     *
     * @param apiId
     * @param userId
     */
    public void createDefaultInfo(String userId, Long apiId) {
        this.id = IdUtil.getSnowflakeNextId();
        this.userId = userId;
        this.apiId = apiId;
    }

    @Schema(description = "ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "用户ID")
    private String userId;

    @Schema(description = "接口ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long apiId;
    @Schema(description = "所属租户ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long tenantId;
    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
