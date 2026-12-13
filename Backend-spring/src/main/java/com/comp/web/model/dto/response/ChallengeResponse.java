package com.comp.web.model.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

/** The personal input a user must solve for a problem. It stays the same until the problem changes. */
public record ChallengeResponse(
        @JsonProperty("problem_id") Long problemId,
        String input,
        @JsonProperty("created_at") LocalDateTime createdAt) {
}
