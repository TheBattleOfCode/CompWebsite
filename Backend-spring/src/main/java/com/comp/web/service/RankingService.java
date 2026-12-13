package com.comp.web.service;

import com.comp.web.model.dto.response.UserRankingResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Leaderboards. Ranks are computed from current scores on every request (equal scores share a rank:
 * 1, 1, 3), so they are never stale.
 */
public interface RankingService {

    /** The leaderboard, optionally narrowed to a country code and/or an establishment name. */
    Page<UserRankingResponse> getLeaderboard(String countryCode, String establishment, Pageable pageable);

    UserRankingResponse getUserRanking(Long userId);

    List<String> getCountries();

    List<String> getEstablishments();

    /** Recomputes every user's total score from their submissions, repairing any drift. */
    void recalculateRankings();
}
