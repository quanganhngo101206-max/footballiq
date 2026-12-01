
package com.footballiq.sync.service;

import com.footballiq.competition.entity.CompetitionSeason;
import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.match.entity.Match;
import com.footballiq.match.service.MatchService;
import com.footballiq.sync.config.SyncProperties;
import com.footballiq.sync.entity.SyncRun;
import com.footballiq.sync.model.FootballMatchData;
import com.footballiq.sync.provider.FootballApiException;
import com.footballiq.sync.provider.FootballApiProvider;
import com.footballiq.match.model.MatchStatus;
import com.footballiq.sync.repository.SyncRunRepository;
import com.footballiq.team.entity.Team;
import com.footballiq.team.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SyncServiceTest {

    private static final String SOURCE = "pitchapi";
    private static final Instant SYNC_TIME =
            Instant.parse("2026-11-05T03:00:00Z");

    @Mock
    private FootballApiProvider provider;

    @Mock
    private TeamService teamService;

    @Mock
    private MatchService matchService;

    @Mock
    private SyncRunRepository syncRunRepository;

    @Mock
    private CompetitionSeasonService competitionSeasonService;

    @Mock
    private PlatformTransactionManager transactionManager;

    private SyncService service;
    private CompetitionSeason competitionSeason;

    @BeforeEach
    void setUp() {
        SyncProperties props = new SyncProperties();
        props.setSourceName(SOURCE);

        competitionSeason = new CompetitionSeason();
        competitionSeason.setSeason("2026/2027");
        Competition competition = new Competition();
        competition.setExternalId("l_1");
        competitionSeason.setCompetition(competition);

        lenient().when(transactionManager.getTransaction(any()))
                .thenReturn(new SimpleTransactionStatus());

        lenient().when(syncRunRepository.save(any(SyncRun.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service = new SyncService(
                provider,
                teamService,
                matchService,
                syncRunRepository,
                props,
                new TransactionTemplate(transactionManager),
                Clock.fixed(SYNC_TIME, ZoneOffset.UTC),
                competitionSeasonService
        );
    }

    @Test
    void newData_loadsOncePerBatch_andInsertsEachTeamOnce() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(
                        match("m1", "t1", "Team A", "t2", "Team B", 2, 1),
                        match("m2", "t1", "Team A", "t3", "Team C", 0, 0)
                ));

        when(teamService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of());

        when(matchService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of());

        service.sync(competitionSeason);

        verify(teamService, times(1))
                .findBySourceNameAndExternalIdIn(eq(SOURCE), anySet());

        verify(matchService, times(1))
                .findBySourceNameAndExternalIdIn(eq(SOURCE), anySet());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Team>> teamCaptor =
                ArgumentCaptor.forClass(Collection.class);

        verify(teamService).saveAll(teamCaptor.capture());

        assertEquals(3, teamCaptor.getValue().size());

        ArgumentCaptor<Collection<Match>> matchCaptor =
                ArgumentCaptor.forClass(Collection.class);

        verify(matchService).saveAll(matchCaptor.capture());

        assertEquals(2, matchCaptor.getValue().size());

        assertTrue(matchCaptor.getValue().stream()
                .allMatch(match ->
                        match.getCompetitionSeason() == competitionSeason));

        SyncRun run = lastSyncRun();

        assertEquals("SUCCESS", run.getStatus());
        assertEquals(2, run.getTotalRecords());
        assertEquals(2, run.getProcessedRecords());
        assertEquals(0, run.getFailedRecords());
        assertNotNull(run.getCompetitionSeason());
    }

    @Test
    void dateOnlyMatch_isPersistedWithUnknownKickoffTime() {
        FootballMatchData dateOnlyMatch = new FootballMatchData(
                "m-date-only",
                new FootballMatchData.TeamData("t1", "Team A"),
                new FootballMatchData.TeamData("t2", "Team B"),
                Instant.parse("2026-11-01T00:00:00Z"),
                false,
                MatchStatus.NOT_STARTED,
                "not_started",
                null,
                null,
                null
        );
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(dateOnlyMatch));
        when(teamService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of());
        when(matchService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of());

        service.sync(competitionSeason);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Match>> matchCaptor =
                ArgumentCaptor.forClass(Collection.class);
        verify(matchService).saveAll(matchCaptor.capture());
        Match savedMatch = matchCaptor.getValue().iterator().next();

        assertFalse(savedMatch.isMatchTimeKnown());
        assertEquals("SUCCESS", lastSyncRun().getStatus());
        assertEquals(1, lastSyncRun().getProcessedRecords());
    }

    @Test
    void unchangedData_onlyTouchesLastSyncedAt() {
        Team home = team("t1", "Team A");
        Team away = team("t2", "Team B");

        Match existing = matchEntity(
                "m1", home, away, 2, 1
        );

        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(
                        match("m1", "t1", "Team A", "t2", "Team B", 2, 1)
                ));

        when(teamService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of(home, away));

        when(matchService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of(existing));

        service.sync(competitionSeason);

        assertEquals(SYNC_TIME, existing.getLastSyncedAt());
        assertNull(existing.getContentChangedAt());

        assertEquals("SUCCESS", lastSyncRun().getStatus());

        verify(teamService, never()).saveAll(any());
        verify(matchService, never()).saveAll(any());
    }

    @Test
    void changedScoreOrTeamName_bumpsContentChangedAt() {
        Team home = team("t1", "Old Team A");
        Team away = team("t2", "Team B");

        Match existing = matchEntity(
                "m1", home, away, 1, 0
        );

        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(
                        match("m1", "t1", "New Team A", "t2", "Team B", 2, 0)
                ));

        when(teamService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of(home, away));

        when(matchService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of(existing));

        service.sync(competitionSeason);

        assertEquals("New Team A", home.getName());
        assertEquals(SYNC_TIME, home.getContentChangedAt());

        assertEquals(Integer.valueOf(2), existing.getHomeScore());
        assertEquals(SYNC_TIME, existing.getContentChangedAt());
        assertEquals(SYNC_TIME, existing.getLastSyncedAt());

        assertEquals("SUCCESS", lastSyncRun().getStatus());

        verify(teamService, never()).saveAll(any());
        verify(matchService, never()).saveAll(any());
    }

    @Test
    void failedBatch_marksSyncRunAsFailed() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(
                        match("m1", "t1", "Team A", "t2", "Team B", 1, 0)
                ));

        when(teamService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenThrow(new RuntimeException("Database unavailable"));

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("FAILED", run.getStatus());
        assertEquals(1, run.getTotalRecords());
        assertEquals(0, run.getProcessedRecords());
        assertEquals(1, run.getFailedRecords());
    }

    @Test
    void emptyList_marksSyncRunAsSuccess() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result());

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("SUCCESS", run.getStatus());
        assertEquals(0, run.getTotalRecords());
        assertEquals(0, run.getProcessedRecords());

        verify(teamService, never())
                .findBySourceNameAndExternalIdIn(anyString(), anySet());
    }

    @Test
    void invalidRecords_areSkippedAndCounted() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(
                        match("m1", "t1", "Team A", "t2", "Team B", 1, 0),
                        new FootballMatchData(
                                "m2",
                                null,
                                new FootballMatchData.TeamData("t3", "Team C"),
                                Instant.parse("2026-11-01T10:00:00Z"),
                                true,
                                MatchStatus.FINISHED,
                                "FINISHED",
                                0, 0, 90)
                ));

        when(teamService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of());

        when(matchService.findBySourceNameAndExternalIdIn(eq(SOURCE), anySet()))
                .thenReturn(List.of());

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("PARTIAL_SUCCESS", run.getStatus());
        assertEquals(2, run.getTotalRecords());
        assertEquals(1, run.getProcessedRecords());
        assertEquals(1, run.getFailedRecords());
        assertTrue(run.getErrorSummary().contains("invalid record"));
    }

    @Test
    void everyKindOfInvalidRecord_isSkipped() {
        List<FootballMatchData> invalidRecords = List.of(
                match(null, "t1", "Team A", "t2", "Team B", 1, 0),
                match("m2", null, "Team A", "t2", "Team B", 1, 0),
                match("m3", "t1", "Team A", null, "Team B", 1, 0),
                match("m4", "t1", "Team A", "t1", "Team A", 1, 0),
                match("m5", "t1", "Team A", "t2", "Team B", null, 0),
                match("m6", "t1", "Team A", "t2", "Team B", 1, null),
                match("m7", "t1", "Team A", "t2", "Team B", -1, 0)
        );

        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(result(invalidRecords.toArray(new FootballMatchData[0])));

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("FAILED", run.getStatus());
        assertEquals(invalidRecords.size(), run.getTotalRecords());
        assertEquals(0, run.getProcessedRecords());
        assertEquals(invalidRecords.size(), run.getFailedRecords());

        verify(teamService, never())
                .findBySourceNameAndExternalIdIn(anyString(), anySet());
    }

    @Test
    void onlyUnmappableRecords_marksSyncRunAsFailed() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenReturn(new FootballApiProvider.FetchResult(
                        List.of(),
                        2
                ));

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("FAILED", run.getStatus());
        assertEquals(2, run.getTotalRecords());
        assertEquals(0, run.getProcessedRecords());
        assertEquals(2, run.getFailedRecords());
    }

    @Test
    void providerFailure_marksSyncRunAsFailed() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenThrow(new FootballApiException("Provider unavailable"));

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("FAILED", run.getStatus());
        assertEquals(0, run.getTotalRecords());
        assertEquals(0, run.getProcessedRecords());
        assertEquals("Provider unavailable", run.getErrorSummary());
    }

    @Test
    void unexpectedException_marksSyncRunAsFailed() {
        when(provider.fetchMatches("l_1", "2026/2027"))
                .thenThrow(new RuntimeException("Unexpected error"));

        service.sync(competitionSeason);

        SyncRun run = lastSyncRun();

        assertEquals("FAILED", run.getStatus());
        assertEquals(0, run.getTotalRecords());
        assertEquals(0, run.getProcessedRecords());
        assertTrue(run.getErrorSummary().contains("Unexpected error"));
    }

    @Test
    void missingCompetitionSeason_abortsBeforeCallingProvider() {
        service.sync(null);

        verify(provider, never()).fetchMatches(anyString(), anyString());
        verify(syncRunRepository, never()).save(any(SyncRun.class));
    }

    @Test
    void scheduledSync_skipsSeasonWithinMinimumInterval() {
        SyncRun recentRun = new SyncRun();
        recentRun.setStartedAt(SYNC_TIME.minusSeconds(60));
        when(competitionSeasonService.findSyncEnabled())
                .thenReturn(List.of(competitionSeason));
        when(syncRunRepository
                .findFirstBySourceNameAndCompetitionSeason_IdOrderByStartedAtDesc(
                        SOURCE,
                        null
                ))
                .thenReturn(Optional.of(recentRun));

        assertTrue(service.syncDueEnabledSeasons().isEmpty());

        verify(provider, never()).fetchMatches(anyString(), anyString());
    }

    private SyncRun lastSyncRun() {
        ArgumentCaptor<SyncRun> captor =
                ArgumentCaptor.forClass(SyncRun.class);

        verify(syncRunRepository, atLeastOnce()).save(captor.capture());

        List<SyncRun> saved = captor.getAllValues();

        return saved.get(saved.size() - 1);
    }

    private static FootballApiProvider.FetchResult result(
            FootballMatchData... matches
    ) {
        return new FootballApiProvider.FetchResult(
                List.of(matches),
                0
        );
    }

    private static FootballMatchData match(
            String matchId,
            String homeId,
            String homeName,
            String awayId,
            String awayName,
            Integer homeScore,
            Integer awayScore
    ) {
        return new FootballMatchData(
                matchId,
                new FootballMatchData.TeamData(homeId, homeName),
                new FootballMatchData.TeamData(awayId, awayName),
                Instant.parse("2026-11-01T10:00:00Z"),
                true,
                MatchStatus.FINISHED,
                "FINISHED",
                homeScore,
                awayScore,
                90
        );
    }

    private static Team team(String externalId, String name) {
        Team team = new Team();
        team.setId(externalId.equals("t1") ? 1L : 2L);
        team.setExternalId(externalId);
        team.setSourceName(SOURCE);
        team.setName(name);
        return team;
    }

    private Match matchEntity(
            String externalId,
            Team home,
            Team away,
            Integer homeScore,
            Integer awayScore
    ) {
        Match match = new Match();
        match.setId(1L);
        match.setExternalId(externalId);
        match.setSourceName(SOURCE);
        match.setHomeTeam(home);
        match.setAwayTeam(away);
        match.setCompetitionSeason(competitionSeason);
        match.setMatchTime(Instant.parse("2026-11-01T10:00:00Z"));
        match.setStatus("FINISHED");
        match.setHomeScore(homeScore);
        match.setAwayScore(awayScore);
        match.setDurationMinutes(90);
        return match;
    }
}
