package com.comp.web.service.impl;

import com.comp.web.exception.ResourceNotFoundException;
import com.comp.web.model.dto.response.UserRankingResponse;
import com.comp.web.model.entity.User;
import com.comp.web.repository.ProblemSubmissionRepository;
import com.comp.web.repository.UserRepository;
import com.comp.web.service.RankingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class RankingServiceImpl implements RankingService {

    private static final Logger log = LoggerFactory.getLogger(RankingServiceImpl.class);

    private final UserRepository userRepository;
    private final ProblemSubmissionRepository submissionRepository;

    public RankingServiceImpl(UserRepository userRepository, ProblemSubmissionRepository submissionRepository) {
        this.userRepository = userRepository;
        this.submissionRepository = submissionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserRankingResponse> getLeaderboard(String countryCode, String establishment, Pageable pageable) {
        String country = normalizeCountry(countryCode);
        String school = blankToNull(establishment);
        Page<User> users = userRepository.findLeaderboard(country, school, pageable);
        List<User> rows = users.getContent();
        Map<Long, long[]> stats = stats(rows);

        List<UserRankingResponse> result = new ArrayList<>(rows.size());
        Integer previousScore = null;
        int rank = 0;
        for (int i = 0; i < rows.size(); i++) {
            User user = rows.get(i);
            int score = score(user);
            if (previousScore == null) {
                rank = (int) userRepository.countAhead(score, country, school) + 1;
            } else if (score != previousScore) {
                rank = (int) pageable.getOffset() + i + 1;
            }
            previousScore = score;
            UserRankingResponse row = toResponse(user, stats.get(user.getId()));
            row.setRank(rank);
            result.add(row);
        }
        return new PageImpl<>(result, pageable, users.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public UserRankingResponse getUserRanking(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        UserRankingResponse response = toResponse(user, stats(List.of(user)).get(user.getId()));
        response.setRank(response.getGlobalRank());
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getCountries() {
        return userRepository.findDistinctCountries();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> getEstablishments() {
        return userRepository.findDistinctEstablishments();
    }

    @Override
    @Transactional
    @Scheduled(cron = "${app.rankings.recalculate-cron:0 30 3 * * *}")
    public void recalculateRankings() {
        Map<Long, Integer> totals = new HashMap<>();
        for (Object[] row : submissionRepository.totalScoresByUser()) {
            totals.put((Long) row[0], ((Number) row[1]).intValue());
        }
        int fixed = 0;
        for (User user : userRepository.findAll()) {
            int expected = totals.getOrDefault(user.getId(), 0);
            if (!Objects.equals(user.getTotalScore(), expected)) {
                user.setTotalScore(expected);
                fixed++;
            }
        }
        if (fixed > 0) {
            log.info("Recalculated total scores: {} users corrected", fixed);
        }
    }

    /** [submissions, problems solved] per user id. */
    private Map<Long, long[]> stats(List<User> users) {
        Map<Long, long[]> stats = new HashMap<>();
        if (users.isEmpty()) {
            return stats;
        }
        List<Long> ids = users.stream().map(User::getId).toList();
        for (Object[] row : submissionRepository.statsByUsers(ids)) {
            stats.put((Long) row[0], new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }
        return stats;
    }

    private UserRankingResponse toResponse(User user, long[] stats) {
        int score = score(user);
        String country = user.getCountryCode();
        String school = blankToNull(user.getEstablishment());
        return UserRankingResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .displayName(user.getDisplayName() != null ? user.getDisplayName() : user.getUsername())
                .profileImageUrl(user.getProfileImageUrl())
                .globalRank((int) userRepository.countAhead(score, null, null) + 1)
                .countryRank(country == null ? null : (int) userRepository.countAhead(score, country, null) + 1)
                .establishmentRank(school == null ? null : (int) userRepository.countAhead(score, null, school) + 1)
                .country(country)
                .establishment(user.getEstablishment())
                .totalScore(score)
                .solvedProblems(stats == null ? 0 : (int) stats[1])
                .totalSubmissions(stats == null ? 0 : (int) stats[0])
                .build();
    }

    private static int score(User user) {
        return user.getTotalScore() == null ? 0 : user.getTotalScore();
    }

    private static String normalizeCountry(String countryCode) {
        String code = blankToNull(countryCode);
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
