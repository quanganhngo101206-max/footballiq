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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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

        assertEquals(0, matchService.getHomeMatches(null, null, VIETNAM_ZONE).size());

        verify(matchRepository).findAllByOrderByMatchTimeAsc();
    }

    @Test
    void getHomeMatches_shouldFilterByCompetitionSeasonOnly() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"))
        );
        when(matchRepository.findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L))
                .thenReturn(List.of());

        assertEquals(0, matchService.getHomeMatches(42L, null, VIETNAM_ZONE).size());

        verify(matchRepository).findAllByCompetitionSeason_IdOrderByMatchTimeAsc(42L);
    }

    @Test
    void getHomeMatches_shouldFilterByCompetitionOnly() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"))
        );
        when(matchRepository.findAllByCompetitionSeason_Competition_IdOrderByMatchTimeAsc(9L))
                .thenReturn(List.of());

        assertEquals(0, matchService.getHomeMatches(null, 9L, VIETNAM_ZONE).size());

        verify(matchRepository).findAllByCompetitionSeason_Competition_IdOrderByMatchTimeAsc(9L);
    }

    @Test
    void getHomeMatches_shouldIntersectSeasonAndCompetitionFilters() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchService matchService = new MatchService(
                matchRepository,
                mock(SyncRunRepository.class),
                new MatchFreshnessEvaluator(120),
                Clock.fixed(Instant.parse("2026-11-23T00:00:00Z"), ZoneId.of("UTC"))
        );
        when(matchRepository
                .findAllByCompetitionSeason_IdAndCompetitionSeason_Competition_IdOrderByMatchTimeAsc(
                        42L,
                        9L
                ))
                .thenReturn(List.of());

        assertEquals(0, matchService.getHomeMatches(42L, 9L, VIETNAM_ZONE).size());

        verify(matchRepository)
                .findAllByCompetitionSeason_IdAndCompetitionSeason_Competition_IdOrderByMatchTimeAsc(
                        42L,
                        9L
                );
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
        Match match = new Match();
        match.setId(1L);
        match.setHomeTeam(team("Home"));
        match.setAwayTeam(team("Away"));
        match.setSourceName(sourceName);
        match.setCompetitionSeason(competitionSeason(seasonId));
        match.setMatchTime(lastSyncedAt);
        match.setStatus("NOT_STARTED");
        match.setLastSyncedAt(lastSyncedAt);
        return match;
    }

    private static CompetitionSeason competitionSeason(Long id) {
        CompetitionSeason competitionSeason = mock(CompetitionSeason.class);
        Competition competition = new Competition();
        competition.setName("Premier League");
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
