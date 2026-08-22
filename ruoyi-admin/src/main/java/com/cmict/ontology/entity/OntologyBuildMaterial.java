package com.cmict.ontology.entity;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.spring.activerecord.Model;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("t_ontology_build_material")
public class OntologyBuildMaterial extends Model<OntologyBuildMaterial> {
    private static final long serialVersionUID = 1L;

    public void createDefaultInfo() {
        this.id = IdUtil.simpleUUID();
        if (this.deleted == null) {
            this.deleted = 0;
        }
    }

    private String id;
    private String dsId;
    private String sessionId;
    private String fileName;
    private String contentType;
    private Long fileSize;
    private String extractedText;
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    @TableLogic
    private Integer deleted;

    @Override
    public Serializable pkVal() {
        return id;
    }
}
