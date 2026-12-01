package com.footballiq.sync.model;

import com.footballiq.match.model.MatchStatus;

import java.time.Instant;

public record FootballMatchData(String sourceMatchId,
                                TeamData homeTeam,
                                TeamData awayTeam,
                                Instant matchTime,
                                boolean matchTimeKnown,
                                MatchStatus status,
                                String rawStatus,
                                Integer scoreHome,
                                Integer scoreAway,
                                Integer durationMinutes
) {

    public record TeamData(
            String sourceTeamId,
            String name
    ) {
    }
}