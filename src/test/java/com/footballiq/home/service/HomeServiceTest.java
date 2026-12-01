
package com.footballiq.home.service;

import com.footballiq.home.dto.HomeResponse;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HomeServiceTest {

    private static final ZoneId GUEST_TIMEZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    private MatchService matchService;

    @Mock
    private Clock clock;

    private static final Instant NOW =
            Instant.parse("2026-11-11T03:00:00Z");

    @InjectMocks
    private HomeService homeService;

    @BeforeEach
    void setUp() {
        when(clock.instant()).thenReturn(NOW);
    }

    private MatchListResponse createMatch(
            Long id,
            String status,
            Instant matchTime
    ) {
        return new MatchListResponse(
                id,
                "Home " + id,
                "Away " + id,
                OffsetDateTime.ofInstant(matchTime, ZoneOffset.ofHours(7)),
                true,
                status,
                1,
                0,
                "FRESH",
                OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC),
                "Premier League",
                "2026/2027"
        );
    }

    @Test
    void getHome_shouldReturnSuccessWhenFixturesHaveData() {
        when(matchService.getMatches(null, null, null, GUEST_TIMEZONE)).thenReturn(
                List.of(createMatch(
                        1L,
                        "FINISHED",
                        NOW.minus(Duration.ofHours(2))
                ))
        );

        HomeResponse response = homeService.getHome();

        assertEquals("SUCCESS", response.fixtures().status());
        assertEquals(1, response.fixtures().items().size());

        verify(matchService).getMatches(null, null, null, GUEST_TIMEZONE);
    }

    @Test
    void getHome_shouldReturnEmptyWhenNoFixturesExist() {
        when(matchService.getMatches(null, null, null, GUEST_TIMEZONE)).thenReturn(List.of());

        HomeResponse response = homeService.getHome();

        assertEquals("EMPTY", response.fixtures().status());
        assertTrue(response.fixtures().items().isEmpty());

        verify(matchService).getMatches(null, null, null, GUEST_TIMEZONE);
    }

    @Test
    void getHome_shouldReturnFailedWhenLoadingFixturesFails() {
        when(matchService.getMatches(null, null, null, GUEST_TIMEZONE))
                .thenThrow(new RuntimeException("Match database error"));

        HomeResponse response = homeService.getHome();

        assertEquals("FAILED", response.fixtures().status());
        assertTrue(response.fixtures().items().isEmpty());

        verify(matchService).getMatches(null, null, null, GUEST_TIMEZONE);
    }

    @Test
    void getHome_shouldSortFixturesByPriority() {
        when(matchService.getMatches(null, null, null, GUEST_TIMEZONE)).thenReturn(List.of(
                createMatch(1L, "FINISHED", NOW.minus(Duration.ofHours(72))),
                createMatch(2L, "NOT_STARTED", NOW.plus(Duration.ofHours(5))),
                createMatch(3L, "FINISHED", NOW.minus(Duration.ofHours(2))),
                createMatch(4L, "LIVE", NOW.minus(Duration.ofHours(1))),
                createMatch(5L, "NOT_STARTED", NOW.plus(Duration.ofHours(30)))
        ));

        HomeResponse response = homeService.getHome();

        List<Long> actualOrder = response.fixtures().items()
                .stream()
                .map(MatchListResponse::id)
                .toList();

        assertEquals(
                List.of(4L, 2L, 3L, 5L, 1L),
                actualOrder
        );
    }

    @Test
    void getHomeForDate_shouldApplyDateAndCompetitionFilters() {
        LocalDate date = LocalDate.of(2026, 11, 25);
        when(matchService.getMatches(date, 9L, 3L, GUEST_TIMEZONE))
                .thenReturn(List.of(createMatch(1L, "NOT_STARTED", NOW)));

        HomeResponse response = homeService.getHomeForDate(date, 9L, 3L);

        assertEquals(1, response.fixtures().items().size());
        verify(matchService).getMatches(date, 9L, 3L, GUEST_TIMEZONE);
    }

    @Test
    void getHomeForDate_shouldPropagateRequestedTimezone() {
        LocalDate date = LocalDate.of(2026, 11, 25);
        ZoneId timezone = ZoneId.of("Europe/London");
        when(matchService.getMatches(date, null, null, timezone)).thenReturn(List.of());

        HomeResponse response = homeService.getHomeForDate(date, null, null, timezone);

        assertEquals("EMPTY", response.fixtures().status());
        verify(matchService).getMatches(date, null, null, timezone);
    }
}
