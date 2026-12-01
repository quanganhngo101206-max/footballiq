package com.footballiq.match.controller;

import com.footballiq.common.response.ApiResponse;
import com.footballiq.common.time.UserTimezoneResolver;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/v1/matches")
public class MatchController {
    private final MatchService matchService;
    private final UserTimezoneResolver userTimezoneResolver;

    public MatchController(MatchService matchService, UserTimezoneResolver userTimezoneResolver) {
        this.matchService = matchService;
        this.userTimezoneResolver = userTimezoneResolver;
    }

    @GetMapping
    public ApiResponse<List<MatchListResponse>> getMatches(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long competitionSeasonId,
            Authentication authentication
    ) {
        return ApiResponse.success(
                "Matches retrieved successfully",
                matchService.getMatches(date, competitionSeasonId, null, userTimezoneResolver.resolve(authentication))
        );
    }

    @GetMapping("/{id}")
    public ApiResponse<MatchListResponse> getMatchDetail(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.success(
                "Match retrieved successfully",
                matchService.getMatchDetail(id, userTimezoneResolver.resolve(authentication))
        );
    }
}