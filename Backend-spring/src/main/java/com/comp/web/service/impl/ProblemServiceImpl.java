package com.comp.web.service.impl;

import com.comp.web.exception.ForbiddenException;
import com.comp.web.exception.ResourceNotFoundException;
import com.comp.web.model.dto.request.CreateProblemRequest;
import com.comp.web.model.dto.request.GeneratorPreviewRequest;
import com.comp.web.model.dto.response.ChallengeResponse;
import com.comp.web.model.dto.response.GeneratorPreviewResponse;
import com.comp.web.model.dto.response.ProblemResponse;
import com.comp.web.model.dto.response.ProblemStatusResponse;
import com.comp.web.model.entity.EProblemType;
import com.comp.web.model.entity.Problem;
import com.comp.web.model.entity.ProblemChallenge;
import com.comp.web.model.entity.ProblemSubmission;
import com.comp.web.model.entity.User;
import com.comp.web.repository.ProblemChallengeRepository;
import com.comp.web.repository.ProblemRepository;
import com.comp.web.repository.ProblemSubmissionRepository;
import com.comp.web.repository.UserRepository;
import com.comp.web.security.CurrentUser;
import com.comp.web.service.ProblemService;
import com.comp.web.service.generator.GeneratorSandbox;
import com.comp.web.service.generator.GeneratorSandbox.GeneratedChallenge;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class ProblemServiceImpl implements ProblemService {

    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final ProblemSubmissionRepository submissionRepository;
    private final ProblemChallengeRepository challengeRepository;
    private final GeneratorSandbox sandbox;

    public ProblemServiceImpl(ProblemRepository problemRepository,
                              UserRepository userRepository,
                              ProblemSubmissionRepository submissionRepository,
                              ProblemChallengeRepository challengeRepository,
                              GeneratorSandbox sandbox) {
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
        this.challengeRepository = challengeRepository;
        this.sandbox = sandbox;
    }

    @Override
    @Transactional
    public ProblemResponse createProblem(CreateProblemRequest request, Long authorId) {
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", authorId));
        sandbox.generate(request.getInputGeneratorCode(), request.getOutputGeneratorCode());

        Problem problem = new Problem();
        apply(problem, request);
        problem.setCreatedBy(author);
        Problem saved = problemRepository.save(problem);
        return toResponse(saved, true, false, 0L, true);
    }

    @Override
    @Transactional(readOnly = true)
    public ProblemResponse getProblem(Long id, CurrentUser viewer) {
        Problem problem = findProblem(id);
        List<Long> ids = List.of(problem.getId());
        boolean solved = !submissionRepository.findSolvedProblemIds(viewer.id(), ids).isEmpty();
        long solvers = solverCounts(ids).getOrDefault(problem.getId(), 0L);
        boolean canEdit = viewer.canEditProblemOf(problem.getCreatedBy().getId());
        return toResponse(problem, true, solved, solvers, canEdit);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProblemResponse> listProblems(EProblemType type, Integer difficulty, String search, boolean mine,
                                              Pageable pageable, CurrentUser viewer) {
        String term = search == null || search.isBlank() ? null : search.trim();
        Page<Problem> page;
        if (mine) {
            User me = userRepository.findById(viewer.id())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", viewer.id()));
            page = problemRepository.findByCreatedBy(me, pageable);
        } else {
            page = problemRepository.search(type, difficulty, term, pageable);
        }

        List<Long> ids = page.getContent().stream().map(Problem::getId).toList();
        Set<Long> solved = ids.isEmpty()
                ? Set.of()
                : new HashSet<>(submissionRepository.findSolvedProblemIds(viewer.id(), ids));
        Map<Long, Long> solvers = solverCounts(ids);
        return page.map(p -> toResponse(p, false, solved.contains(p.getId()),
                solvers.getOrDefault(p.getId(), 0L), viewer.canEditProblemOf(p.getCreatedBy().getId())));
    }

    @Override
    @Transactional
    public ProblemResponse updateProblem(Long id, CreateProblemRequest request, CurrentUser editor) {
        Problem problem = findProblem(id);
        requireEditor(problem, editor);
        sandbox.generate(request.getInputGeneratorCode(), request.getOutputGeneratorCode());

        boolean generatorsChanged =
                !Objects.equals(blankToNull(problem.getInputGeneratorCode()), blankToNull(request.getInputGeneratorCode()))
                || !Objects.equals(problem.getOutputGeneratorCode(), request.getOutputGeneratorCode());
        apply(problem, request);
        Problem saved = problemRepository.save(problem);
        if (generatorsChanged) {
            challengeRepository.deleteByProblem(saved);
        }
        long solvers = solverCounts(List.of(saved.getId())).getOrDefault(saved.getId(), 0L);
        boolean solved = !submissionRepository.findSolvedProblemIds(editor.id(), List.of(saved.getId())).isEmpty();
        return toResponse(saved, true, solved, solvers, true);
    }

    @Override
    @Transactional
    public void deleteProblem(Long id, CurrentUser editor) {
        Problem problem = findProblem(id);
        requireEditor(problem, editor);
        List<Long> affectedUsers = submissionRepository.findUserIdsByProblem(problem);
        challengeRepository.deleteByProblem(problem);
        submissionRepository.deleteByProblem(problem);
        problemRepository.delete(problem);
        problemRepository.flush();
        for (Long userId : affectedUsers) {
            userRepository.updateTotalScore(userId, submissionRepository.sumScoreByUserId(userId));
        }
    }

    @Override
    public GeneratorPreviewResponse preview(GeneratorPreviewRequest request) {
        GeneratedChallenge result = sandbox.generate(request.inputGeneratorCode(), request.outputGeneratorCode());
        return new GeneratorPreviewResponse(result.input(), result.output());
    }

    /**
     * Deliberately not one transaction: generation may take up to the sandbox timeout and must not hold a
     * database connection, and if two requests race to create the challenge, the loser reads the winner's row.
     */
    @Override
    public ChallengeResponse getOrCreateChallenge(Long problemId, Long userId) {
        return challengeRepository.findByUserIdAndProblemId(userId, problemId)
                .map(this::toChallengeResponse)
                .orElseGet(() -> createChallenge(problemId, userId));
    }

    private ChallengeResponse createChallenge(Long problemId, Long userId) {
        Problem problem = findProblem(problemId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        GeneratedChallenge generated = sandbox.generate(problem.getInputGeneratorCode(),
                problem.getOutputGeneratorCode());

        ProblemChallenge challenge = new ProblemChallenge();
        challenge.setProblem(problem);
        challenge.setUser(user);
        challenge.setInput(generated.input());
        challenge.setExpectedOutput(generated.output());
        try {
            return toChallengeResponse(challengeRepository.saveAndFlush(challenge));
        } catch (DataIntegrityViolationException raced) {
            return challengeRepository.findByUserIdAndProblemId(userId, problemId)
                    .map(this::toChallengeResponse)
                    .orElseThrow(() -> raced);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ProblemStatusResponse getStatus(Long problemId, Long userId) {
        Problem problem = findProblem(problemId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        boolean solved = submissionRepository.existsByUserAndProblemAndIsCorrectTrue(user, problem);
        long attempts = submissionRepository.countByUserAndProblem(user, problem);
        int best = submissionRepository.findFirstByUserAndProblemOrderByScoreDescSubmittedAtAsc(user, problem)
                .map(ProblemSubmission::getScore)
                .orElse(0);
        return new ProblemStatusResponse(problemId, solved, attempts, best);
    }

    private Problem findProblem(Long id) {
        return problemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Problem", "id", id));
    }

    private static void requireEditor(Problem problem, CurrentUser editor) {
        if (!editor.canEditProblemOf(problem.getCreatedBy().getId())) {
            throw new ForbiddenException("Only the problem's author or an admin can change it");
        }
    }

    private static void apply(Problem problem, CreateProblemRequest request) {
        problem.setTitle(request.getTitle().trim());
        problem.setDescription(request.getDescription());
        problem.setType(request.getType());
        problem.setInputGeneratorCode(blankToNull(request.getInputGeneratorCode()));
        problem.setOutputGeneratorCode(request.getOutputGeneratorCode());
        problem.setSampleInput(blankToNull(request.getSampleInput()));
        problem.setSampleOutput(blankToNull(request.getSampleOutput()));
        problem.setDifficultyLevel(request.getDifficultyLevel());
        problem.setMaxScore(request.getMaxScore());
    }

    private Map<Long, Long> solverCounts(Collection<Long> problemIds) {
        Map<Long, Long> counts = new HashMap<>();
        if (problemIds.isEmpty()) {
            return counts;
        }
        for (Object[] row : submissionRepository.countSolversByProblem(problemIds)) {
            counts.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return counts;
    }

    private ChallengeResponse toChallengeResponse(ProblemChallenge challenge) {
        return new ChallengeResponse(challenge.getProblem().getId(), challenge.getInput(), challenge.getCreatedAt());
    }

    /**
     * @param withDescription false for list rows, which leave out the long text
     * @param canEdit         whether to include the generator code, which reveals answers
     */
    private static ProblemResponse toResponse(Problem problem, boolean withDescription, boolean solved,
                                              long solverCount, boolean canEdit) {
        return ProblemResponse.builder()
                .id(problem.getId())
                .title(problem.getTitle())
                .description(withDescription ? problem.getDescription() : null)
                .type(problem.getType())
                .sampleInput(withDescription ? problem.getSampleInput() : null)
                .sampleOutput(withDescription ? problem.getSampleOutput() : null)
                .difficultyLevel(problem.getDifficultyLevel())
                .maxScore(problem.getMaxScore())
                .createdAt(problem.getCreatedAt())
                .updatedAt(problem.getUpdatedAt())
                .createdByUsername(problem.getCreatedBy() != null ? problem.getCreatedBy().getUsername() : null)
                .solved(solved)
                .solverCount(solverCount)
                .canEdit(canEdit)
                .inputGeneratorCode(canEdit && withDescription ? problem.getInputGeneratorCode() : null)
                .outputGeneratorCode(canEdit && withDescription ? problem.getOutputGeneratorCode() : null)
                .build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
