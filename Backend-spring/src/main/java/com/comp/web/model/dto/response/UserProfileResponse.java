package com.comp.web.model.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** A user's profile. Email is included only for the user themselves and for admins. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserProfileResponse implements Pageable {
    private Long id;
    private String username;
    private String email;

    @JsonProperty("display_name")
    private String displayName;

    @JsonProperty("country_code")
    private String countryCode;

    private String establishment;

    @JsonProperty("profile_image_url")
    private String profileImageUrl;

    @JsonProperty("total_score")
    private Integer totalScore;

    @JsonProperty("solved_problems")
    private Long solvedProblems;

    @JsonProperty("total_submissions")
    private Long totalSubmissions;

    @JsonProperty("global_rank")
    private Integer globalRank;

    private List<String> roles;
}
