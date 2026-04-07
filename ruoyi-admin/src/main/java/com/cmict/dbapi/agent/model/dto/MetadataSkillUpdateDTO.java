package com.cmict.dbapi.agent.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 更新元数据技能 DTO
 */
@Data
public class MetadataSkillUpdateDTO {

    @NotNull(message = "ID不能为空")
    @Schema(description = "主键ID")
    private Long id;

    @NotBlank(message = "技能名称不能为空")
    @Size(max = 200, message = "技能名称长度不能超过200")
    @Schema(description = "技能名称")
    private String skillName;

    @Schema(description = "技能内容")
    private String skillContent;
}
