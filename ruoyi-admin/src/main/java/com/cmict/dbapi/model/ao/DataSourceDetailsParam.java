package com.cmict.dbapi.model.ao;

import com.cmict.frame.core.model.PrimaryKey;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 数据源详情 查询参数
 *
 * @author wangzh
 * @version 2023/8/18
 * @since 2023/8/18
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
public class DataSourceDetailsParam extends PrimaryKey {

    private static final long serialVersionUID = 1L;

    @Schema(description = "是否加密传参：0 否；1 SM4加密Base64形式（默认）；2 SM4加密Hex形式")
    private Integer encrypt = 1;

}
