package com.cmict.dbapi.model.vo;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.util.List;

/**
 * 数据接口详情 数据展示类
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class DataApiDetails extends DataApiPageVO {

    private static final long serialVersionUID = 1L;

    @Schema(description = "执行sql")
    private String executedSql;

    @Schema(description = "分页查询自定义计数sql")
    private String countSql;

    @Schema(description = "接口参数")
    private List<ApiParamInfo> params;

    @Schema(description = "接口地址")
    private String dpiURL;

    @Schema(description = "用户令牌")
    private String key;

    @Schema(description = "服务目录ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long catalogId;

    @Schema(description = "用户入参")
    private String userParam;
}
