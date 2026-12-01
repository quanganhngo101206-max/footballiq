package com.footballiq.match.dto;

import java.time.LocalDate;
import java.util.List;

public record MatchDayGroup(LocalDate date, List<CompetitionGroup> competitions) {
    public MatchDayGroup {
        competitions = List.copyOf(competitions);
    }

    public record CompetitionGroup(
            String name,
            String season,
            List<MatchListResponse> matches
    ) {
        public CompetitionGroup {
            matches = List.copyOf(matches);
        }
    }
}
