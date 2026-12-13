package com.comp.web.controller;

import com.comp.web.model.dto.response.PageDto;
import com.comp.web.model.dto.response.SingleResultDto;
import com.comp.web.model.dto.response.UserRankingResponse;
import com.comp.web.service.RankingService;
import com.comp.web.service.impl.UserDetailsImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/rankings")
@Tag(name = "Rankings", description = "Leaderboards by total score")
@SecurityRequirement(name = "bearerAuth")
public class RankingController {

    private final RankingService rankingService;

    public RankingController(RankingService rankingService) {
        this.rankingService = rankingService;
    }

    @GetMapping
    @Operation(summary = "Leaderboard", description = "Optional filters: country (ISO code) and establishment")
    public ResponseEntity<PageDto<UserRankingResponse>> getLeaderboard(
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String establishment,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(PageRequests.toDto(
                rankingService.getLeaderboard(country, establishment, PageRequests.of(page, size))));
    }

    @GetMapping("/global")
    @Operation(summary = "Global leaderboard")
    public ResponseEntity<PageDto<UserRankingResponse>> getGlobalRankings(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(PageRequests.toDto(
                rankingService.getLeaderboard(null, null, PageRequests.of(page, size))));
    }

    @GetMapping("/country/{countryCode}")
    @Operation(summary = "Country leaderboard")
    public ResponseEntity<PageDto<UserRankingResponse>> getCountryRankings(
            @PathVariable String countryCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(PageRequests.toDto(
                rankingService.getLeaderboard(countryCode, null, PageRequests.of(page, size))));
    }

    @GetMapping("/establishment")
    @Operation(summary = "Establishment leaderboard", description = "Matched by name, ignoring case")
    public ResponseEntity<PageDto<UserRankingResponse>> getEstablishmentRankings(
            @RequestParam String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(PageRequests.toDto(
                rankingService.getLeaderboard(null, name, PageRequests.of(page, size))));
    }

    @GetMapping("/countries")
    @Operation(summary = "Countries that have ranked users")
    public ResponseEntity<SingleResultDto<List<String>>> getCountries() {
        return ResponseEntity.ok(new SingleResultDto<>(rankingService.getCountries()));
    }

    @GetMapping("/establishments")
    @Operation(summary = "Establishments that have ranked users")
    public ResponseEntity<SingleResultDto<List<String>>> getEstablishments() {
        return ResponseEntity.ok(new SingleResultDto<>(rankingService.getEstablishments()));
    }

    @GetMapping("/me")
    @Operation(summary = "Your ranking")
    public ResponseEntity<SingleResultDto<UserRankingResponse>> getMyRanking(
            @AuthenticationPrincipal UserDetailsImpl user) {
        return ResponseEntity.ok(new SingleResultDto<>(rankingService.getUserRanking(user.getId())));
    }

    @GetMapping("/user/{userId}")
    @Operation(summary = "A user's ranking")
    public ResponseEntity<SingleResultDto<UserRankingResponse>> getUserRanking(@PathVariable Long userId) {
        return ResponseEntity.ok(new SingleResultDto<>(rankingService.getUserRanking(userId)));
    }

    @PostMapping("/recalculate")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Recalculate scores", description = "Admins. Recomputes every total score from submissions")
    public ResponseEntity<Void> recalculateRankings() {
        rankingService.recalculateRankings();
        return ResponseEntity.noContent().build();
    }
}
