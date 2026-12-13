package com.comp.web.model.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissionResultResponse {

    @JsonProperty("submission_id")
    private Long submissionId;

    @JsonProperty("is_correct")
    private Boolean isCorrect;

    /** Points awarded by this submission: the problem's max score the first time it is solved, else 0. */
    private Integer score;

    /** Whether the user had already solved this problem before this submission. */
    @JsonProperty("already_solved")
    private Boolean alreadySolved;

    /** The user's total score after this submission. */
    @JsonProperty("total_score")
    private Integer totalScore;

    private String message;
}
