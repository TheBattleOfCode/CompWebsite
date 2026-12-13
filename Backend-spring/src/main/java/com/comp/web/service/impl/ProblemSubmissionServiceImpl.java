package com.comp.web.service.impl;

import com.comp.web.exception.BadRequestException;
import com.comp.web.exception.ResourceNotFoundException;
import com.comp.web.model.dto.request.SubmitProblemRequest;
import com.comp.web.model.dto.response.ProblemSubmissionResponse;
import com.comp.web.model.dto.response.SubmissionResultResponse;
import com.comp.web.model.entity.Problem;
import com.comp.web.model.entity.ProblemChallenge;
import com.comp.web.model.entity.ProblemSubmission;
import com.comp.web.model.entity.User;
import com.comp.web.repository.ProblemChallengeRepository;
import com.comp.web.repository.ProblemRepository;
import com.comp.web.repository.ProblemSubmissionRepository;
import com.comp.web.repository.UserRepository;
import com.comp.web.service.AnswerMatcher;
import com.comp.web.service.ProblemSubmissionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProblemSubmissionServiceImpl implements ProblemSubmissionService {

    private final ProblemSubmissionRepository submissionRepository;
    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final ProblemChallengeRepository challengeRepository;

    public ProblemSubmissionServiceImpl(ProblemSubmissionRepository submissionRepository,
                                        ProblemRepository problemRepository,
                                        UserRepository userRepository,
                                        ProblemChallengeRepository challengeRepository) {
        this.submissionRepository = submissionRepository;
        this.problemRepository = problemRepository;
        this.userRepository = userRepository;
        this.challengeRepository = challengeRepository;
    }

    @Override
    @Transactional
    public SubmissionResultResponse submitProblem(SubmitProblemRequest request, Long userId) {
        Long problemId = request.getProblemId();
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem", "id", problemId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        // The lock serialises this user's submissions to this problem, so points cannot be awarded twice.
        ProblemChallenge challenge = challengeRepository.findForUpdate(userId, problemId)
                .orElseThrow(() -> new BadRequestException(
                        "Get your input for this problem before submitting an answer"));

        boolean alreadySolved = submissionRepository.existsByUserAndProblemAndIsCorrectTrue(user, problem);
        boolean correct = AnswerMatcher.matches(request.getAnswer(), challenge.getExpectedOutput());
        int awarded = correct && !alreadySolved ? problem.getMaxScore() : 0;

        ProblemSubmission submission = new ProblemSubmission();
        submission.setProblem(problem);
        submission.setUser(user);
        submission.setSubmittedAnswer(request.getAnswer());
        submission.setIsCorrect(correct);
        submission.setScore(awarded);
        ProblemSubmission saved = submissionRepository.save(submission);

        int total = (user.getTotalScore() == null ? 0 : user.getTotalScore()) + awarded;
        if (awarded > 0) {
            // An atomic SQL increment: a read-modify-write here could lose points to a concurrent
            // correct answer on another problem.
            userRepository.addToTotalScore(userId, awarded);
        }

        return SubmissionResultResponse.builder()
                .submissionId(saved.getId())
                .isCorrect(correct)
                .score(awarded)
                .alreadySolved(alreadySolved)
                .totalScore(total)
                .message(message(correct, alreadySolved, awarded))
                .build();
    }

    private static String message(boolean correct, boolean alreadySolved, int awarded) {
        if (!correct) {
            return "Incorrect answer. Try again.";
        }
        if (alreadySolved) {
            return "Correct again! You already earned the points for this problem.";
        }
        return "Correct answer! +" + awarded + " points.";
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProblemSubmissionResponse> getSubmissionsByUser(Long userId, Pageable pageable) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        return submissionRepository.findByUser(user, pageable).map(ProblemSubmissionServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProblemSubmissionResponse> getSubmissionsByProblem(Long problemId, Pageable pageable) {
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem", "id", problemId));
        return submissionRepository.findByProblem(problem, pageable).map(ProblemSubmissionServiceImpl::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ProblemSubmissionResponse getBestSubmissionByUserAndProblem(Long userId, Long problemId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Problem problem = problemRepository.findById(problemId)
                .orElseThrow(() -> new ResourceNotFoundException("Problem", "id", problemId));
        return submissionRepository.findFirstByUserAndProblemOrderByScoreDescSubmittedAtAsc(user, problem)
                .map(ProblemSubmissionServiceImpl::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("No submission for this problem yet"));
    }

    @Override
    @Transactional(readOnly = true)
    public Long countSolvedProblemsByUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Long count = submissionRepository.countSolvedProblemsByUser(user);
        return count == null ? 0L : count;
    }

    @Override
    @Transactional(readOnly = true)
    public Integer getTotalScoreByUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        return user.getTotalScore() == null ? 0 : user.getTotalScore();
    }

    private static ProblemSubmissionResponse toResponse(ProblemSubmission submission) {
        return ProblemSubmissionResponse.builder()
                .id(submission.getId())
                .problemId(submission.getProblem().getId())
                .problemTitle(submission.getProblem().getTitle())
                .username(submission.getUser().getUsername())
                .submittedAnswer(submission.getSubmittedAnswer())
                .isCorrect(submission.getIsCorrect())
                .score(submission.getScore())
                .submittedAt(submission.getSubmittedAt())
                .build();
    }
}
