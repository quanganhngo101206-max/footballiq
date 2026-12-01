package com.footballiq.competition.dto;

public record CompetitionSeasonOption(
        Long id,
        Long competitionId,
        String competitionName,
        String countryCode,
        String season,
        Boolean freeTierAvailable,
        boolean syncEnabled
) {
}
