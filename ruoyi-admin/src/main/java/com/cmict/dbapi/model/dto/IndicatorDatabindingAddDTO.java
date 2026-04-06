package com.cmict.dbapi.model.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.web.multipart.MultipartFile;

import java.io.Serializable;
import java.util.List;

/**
 * 指标数据绑定 数据传输类
 *
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class IndicatorDatabindingAddDTO implements Serializable {

    private static final long serialVersionUID = 1L;
    @Schema(description = "自增主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "所属主题主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "所属主题名称")
    private String catalogName;

    @Schema(description = "所属主题编码")
    private String catalogCode;

    @Schema(description = "所属指标主键")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long metricId;

    @Schema(description = "所属指标名称")
    private String metricName;
    @Schema(description = "所属指标编码")
    private String metricCode;
    @Schema(description = "指标数据来源：人工录入/统计计算")
    private String dataSource;

    @Schema(description = "指标类型：单值数据，多行数据")
    private String metricType;

    @Schema(description = "录入指标值（单值/多行数据存储多条）")
    private String inputValue;

    @Schema(description = "挂接状态（未挂接 已挂接）")
    @TableField(value = "hook_status")
    private String hookStatus;

    @Schema(description = "备注字段")
    private String remark;


    @Schema(description = "请求方式", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "请求方式不能为空")

    private String requestMethod;

    @Schema(description = "返回结果类型", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "返回结果类型不能为空")
    private String resultType;


    @Schema(description = "是否已禁用：0 否，1 是")
    @Min(value = 0, message = "是否已禁用：0 否，1 是")
    @Max(value = 1, message = "是否已禁用：0 否，1 是")
    private Integer disabled;

    @Schema(description = "人工录入-多行数据-数据维度id")
    private String metricWdId;

    @Schema(description = "人工录入-多行数据-文件")
    private MultipartFile file;
    @Schema(description = "统计计算-传入参数")
    private List<ApiParamDTO> params;

    @Schema(description = "统计计算-数据源ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dsId;

    @Schema(description = "统计计算-执行sql", requiredMode = Schema.RequiredMode.REQUIRED)
    @Size(max = 70000, message = "执行sql(加密后)长度不能超过70000个字符")
    private String executedSql;

    @Schema(description = "统计计算-分页查询自定义计数sql")
    @Size(max = 70000, message = "计数sql(加密后)长度不能超过70000个字符")
    private String countSql;

    @Schema(description = "统计计算-数据源名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dsName;
    @Schema(description = "统计计算-记录数限制：0 无限制，>0 对应限制数量")
    private Integer recordNum;
}
