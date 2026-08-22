package com.cmict.ontology.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "Update object-level ontology")
public class OntologyObjectUpdateDTO {

    @NotBlank(message = "dsId is required")
    private String dsId;

    @NotBlank(message = "objectCode is required")
    private String objectCode;

    @NotNull(message = "objectJson is required")
    @Schema(description = "Full object document JSON")
    private Object objectJson;
}
