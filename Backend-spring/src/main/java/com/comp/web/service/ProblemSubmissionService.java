package com.comp.web.service;

import com.comp.web.model.dto.request.SubmitProblemRequest;
import com.comp.web.model.dto.response.ProblemSubmissionResponse;
import com.comp.web.model.dto.response.SubmissionResultResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProblemSubmissionService {

    /**
     * Grades an answer against the user's personal input for the problem. The problem's points are awarded
     * on the first correct answer only.
     */
    SubmissionResultResponse submitProblem(SubmitProblemRequest request, Long userId);

    Page<ProblemSubmissionResponse> getSubmissionsByUser(Long userId, Pageable pageable);

    Page<ProblemSubmissionResponse> getSubmissionsByProblem(Long problemId, Pageable pageable);

    ProblemSubmissionResponse getBestSubmissionByUserAndProblem(Long userId, Long problemId);

    Long countSolvedProblemsByUser(Long userId);

    Integer getTotalScoreByUser(Long userId);
}
