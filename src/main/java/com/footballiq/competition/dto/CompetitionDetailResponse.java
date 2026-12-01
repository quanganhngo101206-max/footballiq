package com.footballiq.competition.dto;

import java.util.List;

public record CompetitionDetailResponse(
        Long id,
        String name,
        String type,
        String countryCode,
        Boolean freeTierAvailable,
        List<CompetitionSeasonDetailResponse> seasons
) {
}
