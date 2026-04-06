package com.cmict.dbapi.model.vo;

import cn.hutool.core.date.DatePattern;
import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.cmict.frame.core.json.LongToStrWriter;
import com.cmict.frame.core.json.StrToLongReader;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

/**
 * 指标分类-主题分页查询 数据展示类
 *
 * @author 刘增璐
 * @version 2025/12/15
 * @since 2025/3/13
 */
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor(force = true)
@AllArgsConstructor
@Accessors(chain = true)
public class ApiCatalogPageVO {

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
    @Schema(description = "父级目录名称")
    private String parentCatalogName;
    @Schema(description = "父级目录编码")
    private String parentCatalogCode;

    @Schema(description = "是否已删除：0 否，1 是")
    @TableLogic
    private Integer deleted;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建人ID")
    private Long creatorId;
    @Schema(description = "创建人姓名")
    private String creator;
    @Schema(description = "创建时间")
    @DateTimeFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    @JsonFormat(timezone = "GMT+8", pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Date createTime;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "是否有子级或指标定义")
    private Boolean hasChildren;

}
