package com.footballiq.team.dto;

import com.footballiq.match.dto.MatchListResponse;

import java.util.List;

public record TeamProfileResponse(
        Long id,
        String name,
        String recentMatchesStatus,
        String recentMatchesMessage,
        List<MatchListResponse> recentMatches
) {
}