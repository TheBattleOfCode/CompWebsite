package com.comp.web.model.dto.response;

import com.comp.web.model.entity.EProblemType;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * A problem as the API shows it. Generator code is included only for callers who may edit the problem
 * (its author or an admin), because it reveals the answers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProblemResponse implements Pageable {
    private Long id;
    private String title;
    private String description;
    private EProblemType type;

    @JsonProperty("sample_input")
    private String sampleInput;

    @JsonProperty("sample_output")
    private String sampleOutput;

    @JsonProperty("difficulty_level")
    private Integer difficultyLevel;

    @JsonProperty("max_score")
    private Integer maxScore;

    @JsonProperty("created_at")
    private LocalDateTime createdAt;

    @JsonProperty("updated_at")
    private LocalDateTime updatedAt;

    @JsonProperty("created_by_username")
    private String createdByUsername;

    /** Whether the current user has solved it. */
    private Boolean solved;

    /** How many users have solved it. */
    @JsonProperty("solver_count")
    private Long solverCount;

    /** Whether the current user may edit it. */
    @JsonProperty("can_edit")
    private Boolean canEdit;

    @JsonProperty("input_generator_code")
    private String inputGeneratorCode;

    @JsonProperty("output_generator_code")
    private String outputGeneratorCode;
}
