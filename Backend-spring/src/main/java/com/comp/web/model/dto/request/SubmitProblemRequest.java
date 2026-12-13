package com.comp.web.model.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmitProblemRequest {
    @NotNull(message = "Problem ID is required")
    @JsonProperty("problem_id")
    private Long problemId;
    
    @NotBlank(message = "Answer is required")
    
    @Size(max = 100000, message = "Answer is too long")
    private String answer;
}
