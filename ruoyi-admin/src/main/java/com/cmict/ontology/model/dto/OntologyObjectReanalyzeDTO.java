package com.cmict.ontology.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "Single object reanalyze request")
public class OntologyObjectReanalyzeDTO {

    @NotBlank(message = "dsId is required")
    private String dsId;

    @NotBlank(message = "objectCode is required")
    private String objectCode;

    @NotNull(message = "modelId is required")
    private Long modelId;

    @Schema(description = "User notes / corrections to previous object ontology")
    private String userNote;

    @Schema(description = "Uploaded text snippets for this reanalyze only")
    private List<FileSnippet> files = new ArrayList<>();

    @Data
    public static class FileSnippet {
        private String fileName;
        private String content;
    }
}
