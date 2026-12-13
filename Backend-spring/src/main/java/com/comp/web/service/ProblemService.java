package com.comp.web.service;

import com.comp.web.model.dto.request.CreateProblemRequest;
import com.comp.web.model.dto.request.GeneratorPreviewRequest;
import com.comp.web.model.dto.response.ChallengeResponse;
import com.comp.web.model.dto.response.GeneratorPreviewResponse;
import com.comp.web.model.dto.response.ProblemResponse;
import com.comp.web.model.dto.response.ProblemStatusResponse;
import com.comp.web.model.entity.EProblemType;
import com.comp.web.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ProblemService {

    /** Creates a problem after checking that its generators run. */
    ProblemResponse createProblem(CreateProblemRequest request, Long authorId);

    ProblemResponse getProblem(Long id, CurrentUser viewer);

    /**
     * Lists problems. Every filter is optional.
     *
     * @param mine only problems the viewer wrote
     */
    Page<ProblemResponse> listProblems(EProblemType type, Integer difficulty, String search, boolean mine,
                                       Pageable pageable, CurrentUser viewer);

    /** Updates a problem; if its generators changed, every user's pending input is regenerated. */
    ProblemResponse updateProblem(Long id, CreateProblemRequest request, CurrentUser editor);

    /** Deletes a problem with its inputs and submissions, and takes its points back from the solvers. */
    void deleteProblem(Long id, CurrentUser editor);

    /** Runs generators once without saving anything. */
    GeneratorPreviewResponse preview(GeneratorPreviewRequest request);

    /** Returns the user's personal input for the problem, generating it on first request. */
    ChallengeResponse getOrCreateChallenge(Long problemId, Long userId);

    ProblemStatusResponse getStatus(Long problemId, Long userId);
}
