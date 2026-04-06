package com.cmict.dbapi.model.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import com.cmict.dbapi.entity.ApiCatalog;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 服务目录树形接口 数据传输类
 *
 * @author 吕胜广
 * @version 2025/3/3
 * @since 2025/3/3
 */
@Data
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiCatalogTreeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long id;

    @Schema(description = "目录名称")
    private String catalogName;
    @Schema(description = "目录编码")
    private String catalogCode;
    @Schema(description = "目录级别")
    private Integer catalogRank;

    @Schema(description = "父级目录ID")
    @JSONField(serializeUsing = LongToStrWriter.class, deserializeUsing = StrToLongReader.class)
    private Long parentId;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "子目录")
    private List<ApiCatalogTreeDTO> children = new ArrayList<>();

    // 构造方法（用于快速转换）
    public ApiCatalogTreeDTO(ApiCatalog apiCatalog) {
        this.id = apiCatalog.getId();
        this.catalogName = apiCatalog.getCatalogName();
        this.catalogCode = apiCatalog.getCatalogCode();
        this.catalogRank = apiCatalog.getCatalogRank();
        this.parentId = apiCatalog.getParentId();
        this.sort = apiCatalog.getSort();
    }

}
