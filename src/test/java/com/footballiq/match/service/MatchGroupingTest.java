package com.footballiq.match.service;

import com.footballiq.match.dto.MatchListResponse;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MatchGroupingTest {

    @Test
    void groupsByLocalMatchDayAndCompetitionSeasonInEncounterOrder() {
        MatchListResponse first = match(1L, "League A", "2026/2027", "2026-11-25T18:00:00+07:00");
        MatchListResponse second = match(2L, "League B", "2026", "2026-11-25T20:00:00+07:00");
        MatchListResponse third = match(3L, "League A", "2026/2027", "2026-11-26T01:00:00+07:00");

        var days = MatchGrouping.groupByDayAndCompetition(List.of(first, second, third));

        assertEquals(2, days.size());
        assertEquals(2, days.get(0).competitions().size());
        assertEquals("League A", days.get(0).competitions().get(0).name());
        assertEquals(1, days.get(0).competitions().get(0).matches().size());
        assertEquals("League A", days.get(1).competitions().get(0).name());
    }

    private static MatchListResponse match(
            Long id,
            String competition,
            String season,
            String dateTime
    ) {
        return new MatchListResponse(
                id,
                "Home",
                "Away",
                OffsetDateTime.parse(dateTime),
                true,
                "NOT_STARTED",
                null,
                null,
                "FRESH",
                null,
                competition,
                season
        );
    }
}
