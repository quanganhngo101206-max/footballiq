package com.footballiq.match.service;

import com.footballiq.match.entity.Match;
import com.footballiq.match.entity.MatchLineupCache;
import com.footballiq.match.repository.MatchLineupCacheRepository;
import com.footballiq.match.repository.MatchRepository;
import com.footballiq.sync.model.MatchLineupData;
import com.footballiq.sync.provider.FootballApiException;
import com.footballiq.sync.provider.FootballApiProvider;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import tools.jackson.databind.ObjectMapper;

class MatchLineupServiceTest {

    @Test
    void firstRequestFetchesAndCachesLineupData() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchLineupCacheRepository cacheRepository = mock(MatchLineupCacheRepository.class);
        FootballApiProvider provider = mock(FootballApiProvider.class);
        Match match = match("m1", "FINISHED");
        MatchLineupData data = lineup();
        when(matchRepository.findById(7L)).thenReturn(Optional.of(match));
        when(cacheRepository.findByMatch_Id(7L)).thenReturn(Optional.empty());
        when(provider.fetchLineups("m1")).thenReturn(data);
        when(cacheRepository.save(any(MatchLineupCache.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MatchLineupService service = new MatchLineupService(
                matchRepository,
                cacheRepository,
                provider,
                new ObjectMapper(),
                Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC)
        );

        var result = service.getLineups(7L);

        assertEquals(data, result.data());
        assertFalse(result.stale());
        assertEquals(null, result.error());
        verify(cacheRepository).save(any(MatchLineupCache.class));
    }

    @Test
    void finishedMatchUsesCachedConfirmedLineups() throws Exception {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchLineupCacheRepository cacheRepository = mock(MatchLineupCacheRepository.class);
        FootballApiProvider provider = mock(FootballApiProvider.class);
        Match match = match("m1", "FINISHED");
        MatchLineupCache cache = new MatchLineupCache();
        cache.setMatch(match);
        cache.setPayload(new ObjectMapper().writeValueAsString(lineup()));
        cache.setFetchedAt(Instant.parse("2026-11-24T00:00:00Z"));
        when(matchRepository.findById(7L)).thenReturn(Optional.of(match));
        when(cacheRepository.findByMatch_Id(7L)).thenReturn(Optional.of(cache));

        MatchLineupService service = new MatchLineupService(
                matchRepository,
                cacheRepository,
                provider,
                new ObjectMapper(),
                Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC)
        );

        var result = service.getLineups(7L);

        assertNotNull(result.data());
        assertEquals(true, result.data().available());
        verify(provider, never()).fetchLineups("m1");
    }

    @Test
    void finishedMatchRefreshesCachedLineupsWithoutPlayerPhotosAfterOneHour() throws Exception {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchLineupCacheRepository cacheRepository = mock(MatchLineupCacheRepository.class);
        FootballApiProvider provider = mock(FootballApiProvider.class);
        Match match = match("m1", "FINISHED");
        MatchLineupCache cache = new MatchLineupCache();
        cache.setMatch(match);
        cache.setPayload(new ObjectMapper().writeValueAsString(lineupWithoutPhotos()));
        cache.setFetchedAt(Instant.parse("2026-11-24T00:00:00Z"));
        MatchLineupData refreshed = lineupWithPhotos();
        when(matchRepository.findById(7L)).thenReturn(Optional.of(match));
        when(cacheRepository.findByMatch_Id(7L)).thenReturn(Optional.of(cache));
        when(provider.fetchLineups("m1")).thenReturn(refreshed);
        when(cacheRepository.save(any(MatchLineupCache.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        MatchLineupService service = new MatchLineupService(
                matchRepository,
                cacheRepository,
                provider,
                new ObjectMapper(),
                Clock.fixed(Instant.parse("2026-11-25T00:00:00Z"), ZoneOffset.UTC)
        );

        var result = service.getLineups(7L);

        assertEquals(refreshed, result.data());
        verify(provider).fetchLineups("m1");
        verify(cacheRepository).save(any(MatchLineupCache.class));
    }

    @Test
    void providerFailureIsShownWhenNoCachedLineupExists() {
        MatchRepository matchRepository = mock(MatchRepository.class);
        MatchLineupCacheRepository cacheRepository = mock(MatchLineupCacheRepository.class);
        FootballApiProvider provider = mock(FootballApiProvider.class);
        when(matchRepository.findById(7L)).thenReturn(Optional.of(match("m1", "NOT_STARTED")));
        when(cacheRepository.findByMatch_Id(7L)).thenReturn(Optional.empty());
        when(provider.fetchLineups("m1")).thenThrow(new FootballApiException("provider unavailable"));

        MatchLineupService service = new MatchLineupService(
                matchRepository,
                cacheRepository,
                provider,
                new ObjectMapper(),
                Clock.systemUTC()
        );

        var result = service.getLineups(7L);

        assertEquals(null, result.data());
        assertNotNull(result.error());
        verify(cacheRepository, never()).save(any(MatchLineupCache.class));
    }

    private static Match match(String externalId, String status) {
        Match match = new Match();
        match.setId(7L);
        match.setExternalId(externalId);
        match.setStatus(status);
        return match;
    }

    private static MatchLineupData lineup() {
        return new MatchLineupData(
                true,
                new MatchLineupData.TeamLineup("4-3-3", true, null, null, java.util.List.of(), java.util.List.of()),
                new MatchLineupData.TeamLineup("4-4-2", true, null, null, java.util.List.of(), java.util.List.of())
        );
    }

    private static MatchLineupData lineupWithoutPhotos() {
        return new MatchLineupData(
                true,
                new MatchLineupData.TeamLineup(
                        "4-3-3", true, null, null,
                        java.util.List.of(new MatchLineupData.Player("p1", "Player One", "9", 4, false, 0.5, 0.8, null, null)),
                        java.util.List.of()
                ),
                new MatchLineupData.TeamLineup(
                        "4-4-2", true, null, null,
                        java.util.List.of(), java.util.List.of()
                )
        );
    }

    private static MatchLineupData lineupWithPhotos() {
        return new MatchLineupData(
                true,
                new MatchLineupData.TeamLineup(
                        "4-3-3", true, null, null,
                        java.util.List.of(),
                        java.util.List.of()
                ),
                new MatchLineupData.TeamLineup(
                        "4-4-2", true, null, null,
                        java.util.List.of(), java.util.List.of()
                )
        );
    }
}
