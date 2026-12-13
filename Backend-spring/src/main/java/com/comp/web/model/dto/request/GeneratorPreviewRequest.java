package com.comp.web.model.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Generator code to dry-run without saving a problem. */
public record GeneratorPreviewRequest(
        @Size(max = 20000, message = "Input generator is too long")
        @JsonProperty("input_generator_code") String inputGeneratorCode,
        @NotBlank(message = "Output generator is required")
        @Size(max = 20000, message = "Output generator is too long")
        @JsonProperty("output_generator_code") String outputGeneratorCode) {
}
