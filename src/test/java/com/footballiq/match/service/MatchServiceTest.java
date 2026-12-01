package com.footballiq.match.service;

import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.entity.Competition;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.entity.Match;
import com.footballiq.match.repository.MatchRepository;
import com.footballiq.sync.entity.SyncRun;
import com.footballiq.sync.repository.SyncRunRepository;
import com.footballiq.team.entity.Team;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class MatchServiceTest {

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Test
    void getMatches_shouldFilterByVietnamCalendarDay() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        SyncRunRepository syncRunRepository = mock(SyncRunRepository.class);
        MatchFreshnessEvaluator freshnessEvaluator = new MatchFreshnessEvaluator(120);
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                syncRunRepository,
                freshnessEvaluator,
                clock
        );
        LocalDate date = LocalDate.of(2026, 11, 23);
        Instant start = date.atStartOfDay(VIETNAM_ZONE).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(VIETNAM_ZONE).toInstant();
        Instant dateStart = date.atStartOfDay(ZoneId.of("UTC")).toInstant();
        Instant dateEnd = date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant();

        Match match = new Match();
        match.setId(1L);
        match.setHomeTeam(team("Home"));
        match.setAwayTeam(team("Away"));
        match.setSourceName("pitchapi");
        match.setCompetitionSeason(competitionSeason(1L));
        match.setMatchTime(start);
        match.setStatus("NOT_STARTED");
        match.setLastSyncedAt(clock.instant());
        when(matchRepository
                .findForLocalDate(start, end, dateStart, dateEnd))
                .thenReturn(List.of(match));

        List<MatchListResponse> matches = matchService.getMatches(date);

        assertEquals(1, matches.size());
        assertEquals("Home", matches.get(0).homeTeam());
        assertEquals("Away", matches.get(0).awayTeam());
        assertEquals(date, matches.get(0).matchTime().toLocalDate());
        verify(matchRepository)
                .findForLocalDate(start, end, dateStart, dateEnd);
    }

    @Test
    void getMatches_shouldUseRequestedTimezoneForDateBoundaryAndResponse() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        SyncRunRepository syncRunRepository = mock(SyncRunRepository.class);
        ZoneId timezone = ZoneId.of("Asia/Tokyo");
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                syncRunRepository,
                new MatchFreshnessEvaluator(120),
                clock
        );
        LocalDate date = LocalDate.of(2026, 11, 23);
        Instant start = Instant.parse("2026-11-22T15:00:00Z");
        Instant end = Instant.parse("2026-11-23T15:00:00Z");
        Instant dateStart = date.atStartOfDay(ZoneId.of("UTC")).toInstant();
        Instant dateEnd = date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant();
        Match match = match("pitchapi", 1L, clock.instant());
        match.setMatchTime(Instant.parse("2026-11-22T16:00:00Z"));
        when(matchRepository.findForLocalDate(start, end, dateStart, dateEnd))
                .thenReturn(List.of(match));

        List<MatchListResponse> matches = matchService.getMatches(date, null, null, timezone);

        assertEquals(1, matches.size());
        assertEquals(ZoneId.of("Asia/Tokyo").getRules().getOffset(match.getMatchTime()),
                matches.get(0).matchTime().getOffset());
        assertEquals(date, matches.get(0).matchTime().toLocalDate());
        assertEquals(ZoneId.of("Asia/Tokyo").getRules().getOffset(clock.instant()),
                matches.get(0).lastSyncedAt().getOffset());
        verify(matchRepository)
                .findForLocalDate(start, end, dateStart, dateEnd);
    }

    @Test
    void getMatches_shouldKeepDateOnlyMatchOnProviderCalendarDateInWesternTimezone() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        SyncRunRepository syncRunRepository = mock(SyncRunRepository.class);
        ZoneId timezone = ZoneId.of("America/Los_Angeles");
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T12:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                syncRunRepository,
                new MatchFreshnessEvaluator(120),
                clock
        );
        LocalDate date = LocalDate.of(2026, 11, 23);
        Instant start = date.atStartOfDay(timezone).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(timezone).toInstant();
        Instant dateStart = date.atStartOfDay(ZoneId.of("UTC")).toInstant();
        Instant dateEnd = date.plusDays(1).atStartOfDay(ZoneId.of("UTC")).toInstant();
        Match dateOnlyMatch = match("pitchapi", 1L, clock.instant());
        dateOnlyMatch.setMatchTime(dateStart);
        dateOnlyMatch.setMatchTimeKnown(false);
        when(matchRepository.findForLocalDate(start, end, dateStart, dateEnd))
                .thenReturn(List.of(dateOnlyMatch));

        List<MatchListResponse> matches = matchService.getMatches(date, null, null, timezone);

        assertEquals(1, matches.size());
        assertEquals(date, matches.get(0).matchTime().toLocalDate());
        assertEquals(timezone.getRules().getOffset(start), matches.get(0).matchTime().getOffset());
    }

    @Test
    void getMatches_shouldFilterBySelectedCompetitionSeason() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        SyncRunRepository syncRunRepository = mock(SyncRunRepository.class);
        MatchService matchService = new MatchService(
                matchRepository,
                syncRunRepository,
                new MatchFreshnessEvaluator(120),
                Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"))
        );

        when(matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L))
                .thenReturn(List.of());

        assertEquals(0, matchService.getMatches(null, 42L).size());

        verify(matchRepository).findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L);
    }

    @Test
    void getHomeMatches_shouldLoadAllMatchesWhenNoFiltersAreProvided() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"))
        );
        when(matchRepository.findAllByOrderByMatchTimeAsc()).thenReturn(List.of());

        MatchService.HomeMatchLists result =
                matchService.getHomeMatches(null, null, VIETNAM_ZONE);

        assertEquals(List.of(), result.legacyMatches());
        assertSame(result.legacyMatches(), result.sectionMatches());
        verify(matchRepository).findAllByOrderByMatchTimeAsc();
        verifyNoMoreInteractions(matchRepository);
    }

    @Test
    void getHomeMatches_shouldLoadSeasonScopeOnceWhenCompetitionIdIsAbsent() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"))
        );
        when(matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L))
                .thenReturn(List.of());

        MatchService.HomeMatchLists result =
                matchService.getHomeMatches(42L, null, VIETNAM_ZONE);

        assertEquals(List.of(), result.legacyMatches());
        assertSame(result.legacyMatches(), result.sectionMatches());
        verify(matchRepository).findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L);
        verifyNoMoreInteractions(matchRepository);
    }

    @Test
    void getHomeMatches_shouldFilterCompetitionInMemoryAfterOneFullScopeRead() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                clock
        );
        Match selected = match("pitchapi", 1L, 10L, 9L, clock.instant());
        Match otherCompetition = match("pitchapi", 1L, 11L, 8L, clock.instant());
        when(matchRepository.findAllByOrderByMatchTimeAsc())
                .thenReturn(List.of(selected, otherCompetition));

        MatchService.HomeMatchLists result =
                matchService.getHomeMatches(null, 9L, VIETNAM_ZONE);

        assertEquals(List.of(10L, 11L),
                result.legacyMatches().stream().map(MatchListResponse::id).toList());
        assertEquals(List.of(10L),
                result.sectionMatches().stream().map(MatchListResponse::id).toList());
        assertSame(result.legacyMatches().get(0), result.sectionMatches().get(0));
        verify(matchRepository).findAllByOrderByMatchTimeAsc();
        verifyNoMoreInteractions(matchRepository);
    }

    @Test
    void getHomeMatches_shouldIntersectCompetitionFilterWithSeasonScopeInMemory() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                clock
        );
        Match selected = match("pitchapi", 42L, 12L, 9L, clock.instant());
        Match otherCompetition = match("pitchapi", 42L, 13L, 10L, clock.instant());
        when(matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L))
                .thenReturn(List.of(selected, otherCompetition));

        MatchService.HomeMatchLists result =
                matchService.getHomeMatches(42L, 9L, VIETNAM_ZONE);

        assertEquals(List.of(12L, 13L),
                result.legacyMatches().stream().map(MatchListResponse::id).toList());
        assertEquals(List.of(12L),
                result.sectionMatches().stream().map(MatchListResponse::id).toList());
        verify(matchRepository).findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L);
        verifyNoMoreInteractions(matchRepository);
    }

    @Test
    void getHomeMatches_shouldKeepLegacyScopeWhenCompetitionFilterHasNoMatches() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                clock
        );
        Match existing = match("pitchapi", 42L, 12L, 9L, clock.instant());
        when(matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L))
                .thenReturn(List.of(existing));

        MatchService.HomeMatchLists result =
                matchService.getHomeMatches(42L, 404L, VIETNAM_ZONE);

        assertEquals(List.of(12L),
                result.legacyMatches().stream().map(MatchListResponse::id).toList());
        assertEquals(List.of(), result.sectionMatches());
        verify(matchRepository).findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L);
        verifyNoMoreInteractions(matchRepository);
    }

    @Test
    void getMatches_shouldMarkDataStaleImmediatelyAfterLatestSyncFails() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        SyncRunRepository syncRunRepository = mock(SyncRunRepository.class);
        MatchFreshnessEvaluator freshnessEvaluator = new MatchFreshnessEvaluator(120);
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                syncRunRepository,
                freshnessEvaluator,
                clock
        );

        Match match = match("pitchapi", 1L, clock.instant().minusSeconds(10));
        SyncRun failedRun = new SyncRun();
        failedRun.setStatus("FAILED");
        when(matchRepository.findAllByOrderByMatchTimeAsc()).thenReturn(List.of(match));
        when(syncRunRepository
                .findFirstBySourceNameAndCompetitionSeason_IdOrderByStartedAtDesc("pitchapi", 1L))
                .thenReturn(Optional.of(failedRun));

        List<MatchListResponse> matches = matchService.getMatches();

        assertEquals("STALE", matches.get(0).freshness());
        assertEquals(
                match.getLastSyncedAt().atZone(VIETNAM_ZONE).toOffsetDateTime(),
                matches.get(0).lastSyncedAt()
        );
    }

    @Test
    void getMatches_shouldKeepDataFreshAfterLatestSyncSucceeds() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        SyncRunRepository syncRunRepository = mock(SyncRunRepository.class);
        MatchFreshnessEvaluator freshnessEvaluator = new MatchFreshnessEvaluator(120);
        Clock clock = Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"));
        MatchService matchService = new MatchService(
                matchRepository,
                syncRunRepository,
                freshnessEvaluator,
                clock
        );

        Match match = match("pitchapi", 1L, clock.instant().minusSeconds(10));
        SyncRun successfulRun = new SyncRun();
        successfulRun.setStatus("SUCCESS");
        when(matchRepository.findAllByOrderByMatchTimeAsc()).thenReturn(List.of(match));
        when(syncRunRepository
                .findFirstBySourceNameAndCompetitionSeason_IdOrderByStartedAtDesc("pitchapi", 1L))
                .thenReturn(Optional.of(successfulRun));

        List<MatchListResponse> matches = matchService.getMatches();

        assertEquals("FRESH", matches.get(0).freshness());
    }

    private static Match match(String sourceName, Long seasonId, Instant lastSyncedAt) {
        return match(sourceName, seasonId, 1L, 9L, lastSyncedAt);
    }

    private static Match match(
            String sourceName,
            Long seasonId,
            Long matchId,
            Long competitionId,
            Instant lastSyncedAt
    ) {
        Match match = new Match();
        match.setId(matchId);
        match.setHomeTeam(team("Home"));
        match.setAwayTeam(team("Away"));
        match.setSourceName(sourceName);
        match.setCompetitionSeason(competitionSeason(seasonId, competitionId));
        match.setMatchTime(lastSyncedAt);
        match.setStatus("NOT_STARTED");
        match.setLastSyncedAt(lastSyncedAt);
        return match;
    }

    private static CompetitionSeason competitionSeason(Long id) {
        return competitionSeason(id, 9L);
    }

    private static CompetitionSeason competitionSeason(Long id, Long competitionId) {
        CompetitionSeason competitionSeason = mock(CompetitionSeason.class);
        Competition competition = mock(Competition.class);
        when(competition.getName()).thenReturn("Premier League");
        when(competition.getId()).thenReturn(competitionId);
        when(competitionSeason.getId()).thenReturn(id);
        when(competitionSeason.getCompetition()).thenReturn(competition);
        when(competitionSeason.getSeason()).thenReturn("2026/2027");
        return competitionSeason;
    }

    private static Team team(String name) {
        Team team = new Team();
        team.setName(name);
        return team;
    }
}
