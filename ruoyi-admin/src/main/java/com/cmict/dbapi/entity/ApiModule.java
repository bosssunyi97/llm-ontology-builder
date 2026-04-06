package com.cmict.dbapi.entity;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 接口模块 实体类
 *
 * @author wangzh
 * @version 2023/8/21
 * @since 2023/8/21
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
@TableName("t_api_module")
public class ApiModule extends Model<ApiModule> {

    private static final long serialVersionUID = 1L;

    /**
     * 创建基本信息
     **/
    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.deleted == null) {
            this.deleted = 0;
        }
    }

    @Schema(description = "ID")
    private String id;

    @Schema(description = "模块名称")
    private String moduleName;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;

    @Schema(description = "更新时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date updateTime;

    @Schema(description = "是否已删除：0 否，1 是")
    @TableLogic
    private Integer deleted;

    @Schema(description = "创建人ID")
    private String creatorId;

    @Schema(description = "创建人姓名")
    private String creator;

    @Schema(description = "编辑人ID")
    private String modifierId;

    @Schema(description = "编辑人姓名")
    private String modifier;

    @Schema(description = "所属租户ID")
    private String tenantId;

    @Override
    public Serializable pkVal() {
        return this.id;
    }

}
