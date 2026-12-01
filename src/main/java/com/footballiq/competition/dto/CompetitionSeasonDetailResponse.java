package com.footballiq.competition.dto;

import java.time.LocalDate;

public record CompetitionSeasonDetailResponse(
        Long id,
        String season,
        LocalDate startDate,
        LocalDate endDate,
        boolean syncEnabled
) {
}
