package com.comp.web.model.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Site-wide counts for the admin dashboard. */
public record AdminStatsResponse(
        long users,
        long moderators,
        long admins,
        long problems,
        long submissions,
        @JsonProperty("correct_submissions") long correctSubmissions) {
}
