package com.footballiq.match.dto;

import java.time.OffsetDateTime;

public record MatchListResponse(Long id,
                                String homeTeam,
                                String awayTeam,
                                OffsetDateTime matchTime,
                                boolean matchTimeKnown,
                                String status,
                                Integer homeScore,
                                Integer awayScore,
                                String freshness,
                                OffsetDateTime lastSyncedAt,
                                String competitionName,
                                String season) {
}
