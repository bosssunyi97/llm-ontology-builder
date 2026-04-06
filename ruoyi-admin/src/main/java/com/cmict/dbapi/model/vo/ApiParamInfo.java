package com.cmict.dbapi.model.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;

/**
 * 接口参数信息 数据展示类
 *
 * @author wangzh
 * @version 2023/8/22
 * @since 2023/8/22
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiParamInfo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "接口ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long apiId;

    @Schema(description = "参数字段")
    private String paramField;

    @Schema(description = "参数名称")
    private String paramName;

    @Schema(description = "字段类型")
    private String fieldType;

    @Schema(description = "是否必填：0 否，1 是")
    private Integer required;

    @Schema(description = "最小值")
    private String minSize;

    @Schema(description = "最大值")
    private String maxSize;

    @Schema(description = "字段校验正则表达式")
    private String regularExpression;

    @Schema(description = "备注")
    private String remark;
    
    @Schema(description = "是否为默认字段：0 否，1 是")
    private Integer defaultField;

}
