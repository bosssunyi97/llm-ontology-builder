package com.cmict.dbapi.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.activerecord.Model;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.Date;

/**
 * 服务日志实体类
 * 记录服务调用的详细信息
 * 
 * @author lilusi
 * @version 1.0
 * @since 2025-02-24
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@Accessors(chain = true)
@TableName("t_service_log")
public class ServiceLog extends Model<ServiceLog> {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "服务ID")
    private String serviceId;

    @Schema(description = "服务名称")
    private String serviceName;

    @Schema(description = "方法")
    private String method;

    @Schema(description = "开始时间")
    private Date startTime;

    @Schema(description = "结束时间")
    private Date endTime;

    @Schema(description = "持续时间")
    private Integer duration;

    @Schema(description = "用户")
    private String user;

    @Schema(description = "IP地址")
    private String ipAddress;

    @Schema(description = "状态 [成功-success,失败-failure]")
    private String status = "success";

    @Schema(description = "日志信息")
    private String logMessage;

    @Schema(description = "错误信息")
    private String errorMessage;

    @Schema(description = "创建时间")
    private Date createdAt;
    @Schema(description = "所属租户ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long tenantId;
    @Override
    public Serializable pkVal() {
        return this.id;
    }
}