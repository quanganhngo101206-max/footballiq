package com.footballiq.match.dto;

import java.time.Instant;

/** Minimal Match data contract exposed to the Analysis module. */
public record MatchAnalysisData(
        Long matchId,
        String sourceMatchId,
        String homeTeam,
        String awayTeam,
        String status,
        Integer homeScore,
        Integer awayScore,
        Integer durationMinutes,
        Instant matchTime
) {
}
