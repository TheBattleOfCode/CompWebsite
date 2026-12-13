package com.comp.web.model.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** The current user's progress on one problem. */
public record ProblemStatusResponse(
        @JsonProperty("problem_id") Long problemId,
        boolean solved,
        long attempts,
        @JsonProperty("best_score") int bestScore) {
}
