package com.comp.web.controller;

import com.comp.web.model.dto.request.CreateProblemRequest;
import com.comp.web.model.dto.request.GeneratorPreviewRequest;
import com.comp.web.model.dto.request.SubmitProblemRequest;
import com.comp.web.model.dto.response.ChallengeResponse;
import com.comp.web.model.dto.response.GeneratorPreviewResponse;
import com.comp.web.model.dto.response.PageDto;
import com.comp.web.model.dto.response.ProblemResponse;
import com.comp.web.model.dto.response.ProblemStatusResponse;
import com.comp.web.model.dto.response.ProblemSubmissionResponse;
import com.comp.web.model.dto.response.SingleResultDto;
import com.comp.web.model.dto.response.SubmissionResultResponse;
import com.comp.web.model.entity.EProblemType;
import com.comp.web.security.CurrentUser;
import com.comp.web.service.ProblemService;
import com.comp.web.service.ProblemSubmissionService;
import com.comp.web.service.impl.UserDetailsImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/problems")
@Tag(name = "Problems", description = "Problems, personal inputs and submissions")
@SecurityRequirement(name = "bearerAuth")
public class ProblemController {

    /** API sort keys and the entity properties they map to. */
    private static final Map<String, String> SORTABLE = new LinkedHashMap<>();

    static {
        SORTABLE.put("id", "id");
        SORTABLE.put("title", "title");
        SORTABLE.put("difficulty_level", "difficultyLevel");
        SORTABLE.put("difficultyLevel", "difficultyLevel");
        SORTABLE.put("max_score", "maxScore");
        SORTABLE.put("maxScore", "maxScore");
        SORTABLE.put("created_at", "createdAt");
        SORTABLE.put("createdAt", "createdAt");
    }

    private final ProblemService problemService;
    private final ProblemSubmissionService submissionService;

    public ProblemController(ProblemService problemService, ProblemSubmissionService submissionService) {
        this.problemService = problemService;
        this.submissionService = submissionService;
    }

    @GetMapping
    @Operation(summary = "List problems",
            description = "Optional filters: type, difficulty, search (in titles), mine (problems you wrote)")
    public ResponseEntity<PageDto<ProblemResponse>> getAllProblems(
            @AuthenticationPrincipal UserDetailsImpl user,
            @RequestParam(required = false) EProblemType type,
            @RequestParam(required = false) Integer difficulty,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "false") boolean mine,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "asc") String sortDir) {
        Pageable pageable = PageRequests.of(page, size, sortBy, sortDir, SORTABLE);
        return ResponseEntity.ok(PageRequests.toDto(
                problemService.listProblems(type, difficulty, search, mine, pageable, CurrentUser.of(user))));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get a problem")
    public ResponseEntity<SingleResultDto<ProblemResponse>> getProblemById(
            @AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long id) {
        return ok(problemService.getProblem(id, CurrentUser.of(user)));
    }

    @GetMapping("/type/{type}")
    @Operation(summary = "List problems of one type", description = "Same as GET /problems?type=")
    public ResponseEntity<PageDto<ProblemResponse>> getProblemsByType(
            @AuthenticationPrincipal UserDetailsImpl user,
            @PathVariable EProblemType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(PageRequests.toDto(problemService.listProblems(type, null, null, false,
                PageRequests.of(page, size, Sort.by("id")), CurrentUser.of(user))));
    }

    @GetMapping("/difficulty/{level}")
    @Operation(summary = "List problems of one difficulty", description = "Same as GET /problems?difficulty=")
    public ResponseEntity<PageDto<ProblemResponse>> getProblemsByDifficultyLevel(
            @AuthenticationPrincipal UserDetailsImpl user,
            @PathVariable Integer level,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(PageRequests.toDto(problemService.listProblems(null, level, null, false,
                PageRequests.of(page, size, Sort.by("id")), CurrentUser.of(user))));
    }

    @PostMapping
    @PreAuthorize("hasRole('MODERATOR') or hasRole('ADMIN')")
    @Operation(summary = "Create a problem",
            description = "Moderators and admins. The generators are run once first; a failing generator gives 400")
    public ResponseEntity<SingleResultDto<ProblemResponse>> createProblem(
            @AuthenticationPrincipal UserDetailsImpl user, @Valid @RequestBody CreateProblemRequest request) {
        ProblemResponse created = problemService.createProblem(request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new SingleResultDto<>(created));
    }

    @PostMapping("/preview")
    @PreAuthorize("hasRole('MODERATOR') or hasRole('ADMIN')")
    @Operation(summary = "Dry-run generators", description = "Runs the generators once and returns the input and output")
    public ResponseEntity<SingleResultDto<GeneratorPreviewResponse>> preview(
            @Valid @RequestBody GeneratorPreviewRequest request) {
        return ok(problemService.preview(request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('MODERATOR') or hasRole('ADMIN')")
    @Operation(summary = "Update a problem", description = "Its author (a moderator) or an admin")
    public ResponseEntity<SingleResultDto<ProblemResponse>> updateProblem(
            @AuthenticationPrincipal UserDetailsImpl user,
            @PathVariable Long id,
            @Valid @RequestBody CreateProblemRequest request) {
        return ok(problemService.updateProblem(id, request, CurrentUser.of(user)));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('MODERATOR') or hasRole('ADMIN')")
    @Operation(summary = "Delete a problem",
            description = "Its author (a moderator) or an admin. Removes its submissions and takes back their points")
    public ResponseEntity<Void> deleteProblem(@AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long id) {
        problemService.deleteProblem(id, CurrentUser.of(user));
        return ResponseEntity.noContent().build();
    }

    @GetMapping({"/{id}/input", "/{id}/generate-input"})
    @Operation(summary = "Get your input",
            description = "Your personal input for the problem. It is generated once and stays the same")
    public ResponseEntity<SingleResultDto<ChallengeResponse>> getInput(
            @AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long id) {
        return ok(problemService.getOrCreateChallenge(id, user.getId()));
    }

    @GetMapping("/{id}/status")
    @Operation(summary = "Your progress on a problem", description = "Whether you solved it, attempts and best score")
    public ResponseEntity<SingleResultDto<ProblemStatusResponse>> getStatus(
            @AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long id) {
        return ok(problemService.getStatus(id, user.getId()));
    }

    @PostMapping("/submit")
    @Operation(summary = "Submit an answer", description = "Graded against your personal input")
    public ResponseEntity<SingleResultDto<SubmissionResultResponse>> submitProblem(
            @AuthenticationPrincipal UserDetailsImpl user, @Valid @RequestBody SubmitProblemRequest request) {
        return ok(submissionService.submitProblem(request, user.getId()));
    }

    @GetMapping("/submissions")
    @Operation(summary = "Your submissions", description = "Newest first")
    public ResponseEntity<PageDto<ProblemSubmissionResponse>> getUserSubmissions(
            @AuthenticationPrincipal UserDetailsImpl user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequests.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt", "id"));
        return ResponseEntity.ok(PageRequests.toDto(submissionService.getSubmissionsByUser(user.getId(), pageable)));
    }

    @GetMapping("/submissions/{problemId}")
    @Operation(summary = "Your best submission for a problem")
    public ResponseEntity<SingleResultDto<ProblemSubmissionResponse>> getBestSubmissionForProblem(
            @AuthenticationPrincipal UserDetailsImpl user, @PathVariable Long problemId) {
        return ok(submissionService.getBestSubmissionByUserAndProblem(user.getId(), problemId));
    }

    @GetMapping("/{id}/submissions")
    @PreAuthorize("hasRole('MODERATOR') or hasRole('ADMIN')")
    @Operation(summary = "All submissions for a problem", description = "Moderators and admins. Newest first")
    public ResponseEntity<PageDto<ProblemSubmissionResponse>> getProblemSubmissions(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequests.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt", "id"));
        return ResponseEntity.ok(PageRequests.toDto(submissionService.getSubmissionsByProblem(id, pageable)));
    }

    @GetMapping("/stats/solved")
    @Operation(summary = "How many problems you solved")
    public ResponseEntity<SingleResultDto<Long>> getSolvedProblemsCount(@AuthenticationPrincipal UserDetailsImpl user) {
        return ok(submissionService.countSolvedProblemsByUser(user.getId()));
    }

    @GetMapping("/stats/score")
    @Operation(summary = "Your total score")
    public ResponseEntity<SingleResultDto<Integer>> getTotalScore(@AuthenticationPrincipal UserDetailsImpl user) {
        return ok(submissionService.getTotalScoreByUser(user.getId()));
    }

    private static <T> ResponseEntity<SingleResultDto<T>> ok(T data) {
        return ResponseEntity.ok(new SingleResultDto<>(data));
    }
}
