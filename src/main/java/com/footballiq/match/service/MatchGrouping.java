package com.footballiq.match.service;

import com.footballiq.match.dto.MatchDayGroup;
import com.footballiq.match.dto.MatchListResponse;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class MatchGrouping {
    private MatchGrouping() {
    }

    public static List<MatchDayGroup> groupByDayAndCompetition(List<MatchListResponse> matches) {
        Map<LocalDate, Map<CompetitionSeasonKey, List<MatchListResponse>>> grouped = new LinkedHashMap<>();
        for (MatchListResponse match : matches) {
            LocalDate date = match.matchTime().toLocalDate();
            CompetitionSeasonKey competition = new CompetitionSeasonKey(
                    match.competitionName(),
                    match.season()
            );
            grouped.computeIfAbsent(date, ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(competition, ignored -> new ArrayList<>())
                    .add(match);
        }

        List<MatchDayGroup> days = new ArrayList<>(grouped.size());
        grouped.forEach((date, competitions) -> {
            List<MatchDayGroup.CompetitionGroup> competitionGroups = competitions.entrySet().stream()
                    .map(entry -> new MatchDayGroup.CompetitionGroup(
                            entry.getKey().name(),
                            entry.getKey().season(),
                            entry.getValue()
                    ))
                    .toList();
            days.add(new MatchDayGroup(date, competitionGroups));
        });
        return List.copyOf(days);
    }

    private record CompetitionSeasonKey(String name, String season) {
    }
}
