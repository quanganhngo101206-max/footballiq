
package com.footballiq.home.service;

import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.follow.dto.FollowedCompetitionResponse;
import com.footballiq.follow.dto.FollowedTeamResponse;
import com.footballiq.follow.service.FollowService;
import com.footballiq.home.config.HomeProperties;
import com.footballiq.home.dto.FeaturedResponse;
import com.footballiq.home.dto.HomeApiResponse;
import com.footballiq.home.dto.HomeResponse;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataAccessResourceFailureException;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HomeServiceTest {

    private static final ZoneId GUEST_TIMEZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    @Mock
    private MatchService matchService;

    @Mock
    private CompetitionRepository competitionRepository;

    @Mock
    private HomeProperties homeProperties;

    @Mock
    private FollowService followService;

    @Mock
    private Clock clock;

    private static final Instant NOW =
            Instant.parse("2026-11-11T03:00:00Z");

    @InjectMocks
    private HomeService homeService;

    @BeforeEach
    void setUp() {
        lenient().when(clock.instant()).thenReturn(NOW);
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

    private static MatchService.HomeMatchLists homeMatchLists(
            List<MatchListResponse> matches
    ) {
        return new MatchService.HomeMatchLists(matches, matches);
    }

    private static MatchService.HomeMatchLists homeMatchLists(
            List<MatchListResponse> legacyMatches,
            List<MatchListResponse> sectionMatches
    ) {
        return new MatchService.HomeMatchLists(legacyMatches, sectionMatches);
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

    @Test
    void getHomeApi_shouldBuildIndependentOverlappingMatchSections() {
        ZoneId timezone = ZoneId.of("UTC");
        when(matchService.getHomeMatches(null, null, timezone)).thenReturn(homeMatchLists(List.of(
                createMatch(1L, "LIVE", NOW),
                createMatch(2L, "NOT_STARTED", NOW.plus(Duration.ofHours(2))),
                createMatch(3L, "FINISHED", NOW.minus(Duration.ofHours(24))),
                createMatch(4L, "FINISHED", NOW.minus(Duration.ofHours(49)))
        )));

        HomeApiResponse response = homeService.getHomeApi(null, null, timezone, null);

        assertEquals("UNAVAILABLE", response.live().status());
        assertTrue(response.live().items().isEmpty());
        assertEquals("SUCCESS", response.today().status());
        assertEquals(List.of(1L, 2L),
                response.today().items().stream().map(MatchListResponse::id).toList());
        assertEquals("SUCCESS", response.upcoming().status());
        assertEquals(List.of(2L), response.upcoming().items().stream().map(MatchListResponse::id).toList());
        assertEquals("SUCCESS", response.recentResults().status());
        assertEquals(List.of(3L),
                response.recentResults().items().stream().map(MatchListResponse::id).toList());
        assertEquals("UNAVAILABLE", response.following().status());
        verify(matchService, times(1)).getHomeMatches(null, null, timezone);
        verifyNoInteractions(followService);
    }

    @Test
    void getHomeApi_shouldUseTimezoneBoundariesAndSevenDayUpcomingWindow() {
        ZoneId timezone = ZoneId.of("America/Los_Angeles");
        when(matchService.getHomeMatches(null, null, timezone)).thenReturn(homeMatchLists(List.of(
                createMatch(1L, "NOT_STARTED", Instant.parse("2026-11-11T07:30:00Z")),
                createMatch(2L, "NOT_STARTED", Instant.parse("2026-11-11T08:30:00Z"))
        )));

        HomeApiResponse response = homeService.getHomeApi(null, null, timezone, null);

        assertEquals(List.of(1L), response.today().items().stream().map(MatchListResponse::id).toList());
        assertEquals(List.of(1L, 2L),
                response.upcoming().items().stream().map(MatchListResponse::id).toList());

        ZoneId utc = ZoneOffset.UTC;
        when(matchService.getHomeMatches(null, null, utc)).thenReturn(homeMatchLists(List.of(
                createMatch(3L, "NOT_STARTED", Instant.parse("2026-11-17T23:59:00Z")),
                createMatch(4L, "NOT_STARTED", Instant.parse("2026-11-18T00:00:00Z"))
        )));

        HomeApiResponse boundaryResponse = homeService.getHomeApi(null, null, utc, null);

        assertEquals(List.of(3L),
                boundaryResponse.upcoming().items().stream().map(MatchListResponse::id).toList());
    }

    @Test
    void getHomeApi_shouldUseFortyEightHourRecentResultsApproximation() {
        ZoneId timezone = ZoneOffset.UTC;
        when(matchService.getHomeMatches(null, null, timezone)).thenReturn(homeMatchLists(List.of(
                createMatch(1L, "FINISHED", NOW.minus(Duration.ofHours(47))),
                createMatch(2L, "FINISHED", NOW.minus(Duration.ofHours(48))),
                createMatch(3L, "FINISHED", NOW.plus(Duration.ofMinutes(1))),
                createMatch(4L, "NOT_STARTED", NOW.minus(Duration.ofHours(1)))
        )));

        HomeApiResponse response = homeService.getHomeApi(null, null, timezone, null);

        assertEquals(List.of(1L),
                response.recentResults().items().stream().map(MatchListResponse::id).toList());
    }

    @Test
    void getHomeApi_shouldReturnFollowingEmptyForAuthenticatedUserWithoutFollows() {
        ZoneId timezone = ZoneOffset.UTC;
        when(matchService.getHomeMatches(null, null, timezone))
                .thenReturn(homeMatchLists(List.of()));
        when(followService.getFollowedTeams("user@example.test")).thenReturn(List.of());
        when(followService.getFollowedCompetitions("user@example.test")).thenReturn(List.of());

        HomeApiResponse response = homeService.getHomeApi(
                null,
                null,
                timezone,
                "user@example.test"
        );

        assertEquals("EMPTY", response.following().status());
        assertTrue(response.following().teams().isEmpty());
        assertTrue(response.following().competitions().isEmpty());
    }

    @Test
    void getHomeApi_shouldIncludeFollowedTeamsAndCompetitions() {
        ZoneId timezone = ZoneOffset.UTC;
        FollowedTeamResponse team = new FollowedTeamResponse(
                7L, "Team", "provider", "team-7", NOW
        );
        FollowedCompetitionResponse competition = new FollowedCompetitionResponse(
                8L, "Competition", "provider", "competition-8", "LEAGUE", true, NOW
        );
        when(matchService.getHomeMatches(null, null, timezone))
                .thenReturn(homeMatchLists(List.of()));
        when(followService.getFollowedTeams("user@example.test")).thenReturn(List.of(team));
        when(followService.getFollowedCompetitions("user@example.test"))
                .thenReturn(List.of(competition));

        HomeApiResponse response = homeService.getHomeApi(
                null,
                null,
                timezone,
                "user@example.test"
        );

        assertEquals("SUCCESS", response.following().status());
        assertEquals(List.of(team), response.following().teams());
        assertEquals(List.of(competition), response.following().competitions());
    }

    @Test
    void getHomeApi_shouldPreserveSuccessfulFollowingDataWhenOtherQueryFails() {
        ZoneId timezone = ZoneOffset.UTC;
        FollowedTeamResponse team = new FollowedTeamResponse(
                7L, "Team", "provider", "team-7", NOW
        );
        when(matchService.getHomeMatches(null, null, timezone))
                .thenReturn(homeMatchLists(List.of()));
        when(followService.getFollowedTeams("user@example.test")).thenReturn(List.of(team));
        when(followService.getFollowedCompetitions("user@example.test"))
                .thenThrow(new DataAccessResourceFailureException("test failure"));

        HomeApiResponse response = homeService.getHomeApi(
                null,
                null,
                timezone,
                "user@example.test"
        );

        assertEquals("FAILED", response.following().status());
        assertEquals(List.of(team), response.following().teams());
        assertNull(response.following().competitions());
    }

    @Test
    void getHomeApi_shouldIsolateMatchRetrievalFailureAndKeepLiveUnavailable() {
        ZoneId timezone = ZoneOffset.UTC;
        when(matchService.getHomeMatches(null, null, timezone))
                .thenThrow(new DataAccessResourceFailureException("test failure"));
        when(homeProperties.getGlobalCompetitionIds()).thenReturn(List.of(1L));
        Competition featured = competition(1L, "Featured");
        when(competitionRepository.findAllById(List.of(1L))).thenReturn(List.of(featured));

        HomeApiResponse response = homeService.getHomeApi(null, null, timezone, null);

        assertEquals("FAILED", response.fixtures().status());
        assertEquals("FAILED", response.today().status());
        assertEquals("FAILED", response.upcoming().status());
        assertEquals("FAILED", response.recentResults().status());
        assertEquals("UNAVAILABLE", response.live().status());
        assertEquals("SUCCESS", response.featured().global().status());
    }

    @Test
    void getHomeApi_shouldPreserveLegacyFixturesScopeWithNewCompetitionFilter() {
        ZoneId timezone = GUEST_TIMEZONE;
        List<MatchListResponse> matches = List.of(
                createMatch(1L, "FINISHED", NOW.minus(Duration.ofHours(72))),
                createMatch(2L, "NOT_STARTED", NOW.plus(Duration.ofHours(5))),
                createMatch(3L, "FINISHED", NOW.minus(Duration.ofHours(2))),
                createMatch(4L, "LIVE", NOW.minus(Duration.ofHours(1)))
        );
        when(matchService.getMatches(null, 9L, null, timezone)).thenReturn(matches);
        when(matchService.getHomeMatches(9L, 3L, timezone))
                .thenReturn(homeMatchLists(matches, List.of()));

        HomeResponse legacyResponse = homeService.getHome(9L, null, timezone);
        clearInvocations(matchService);
        HomeApiResponse apiResponse = homeService.getHomeApi(9L, 3L, timezone, null);

        assertEquals(legacyResponse.fixtures(), apiResponse.fixtures());
        assertEquals("EMPTY", apiResponse.today().status());
        verify(matchService, never()).getMatches(null, 9L, null, timezone);
        verify(matchService).getHomeMatches(9L, 3L, timezone);
    }

    @Test
    void getHomeApi_shouldNotHideUnexpectedProgrammingErrors() {
        ZoneId timezone = ZoneOffset.UTC;
        when(matchService.getHomeMatches(null, null, timezone))
                .thenThrow(new IllegalStateException("unexpected"));

        assertThrows(IllegalStateException.class,
                () -> homeService.getHomeApi(null, null, timezone, null));
    }

    @Test
    void getFeatured_shouldReturnEmptyForEmptyConfiguration() {
        when(homeProperties.getGlobalCompetitionIds()).thenReturn(List.of());
        when(homeProperties.getDomestic()).thenReturn(Map.of());

        FeaturedResponse response = homeService.getFeatured();

        assertEquals("EMPTY", response.global().status());
        assertEquals("EMPTY", response.domestic().status());
        assertTrue(response.domestic().byCountryCode().isEmpty());
        verifyNoInteractions(competitionRepository);
    }

    @Test
    void getFeatured_shouldResolveConfiguredIdsInOrderAndGroupDomesticByCountryCode() {
        when(homeProperties.getGlobalCompetitionIds()).thenReturn(List.of(2L, 1L));
        when(homeProperties.getDomestic()).thenReturn(Map.of("TEST_CODE", List.of(3L)));
        Competition globalOne = competition(1L, "Global One");
        Competition globalTwo = competition(2L, "Global Two");
        Competition domestic = domesticCompetition(3L, "Domestic Three", "TEST_CODE");
        when(competitionRepository.findAllById(List.of(2L, 1L))).thenReturn(List.of(
                globalOne,
                globalTwo
        ));
        when(competitionRepository.findAllById(List.of(3L))).thenReturn(List.of(
                domestic
        ));

        FeaturedResponse response = homeService.getFeatured();

        assertEquals("SUCCESS", response.global().status());
        assertEquals(
                List.of(2L, 1L),
                response.global().items().stream().map(item -> item.id()).toList()
        );
        assertEquals("SUCCESS", response.domestic().status());
        assertEquals("SUCCESS", response.domestic().byCountryCode().get("TEST_CODE").status());
        assertEquals("TEST_CODE",
                response.domestic().byCountryCode().get("TEST_CODE").items().get(0).countryCode());
    }

    @Test
    void getFeatured_shouldFailOnlyInvalidGroupsAndPreserveValidDomesticGroup() {
        Map<String, List<Long>> domestic = new LinkedHashMap<>();
        domestic.put("GOOD_CODE", List.of(7L));
        domestic.put("BAD_CODE", List.of(8L));
        when(homeProperties.getGlobalCompetitionIds()).thenReturn(List.of(99L));
        when(homeProperties.getDomestic()).thenReturn(domestic);
        Competition valid = domesticCompetition(7L, "Valid Domestic", "GOOD_CODE");
        Competition mismatched = domesticCompetition(8L, "Mismatched Domestic", "OTHER_CODE");
        when(competitionRepository.findAllById(List.of(99L))).thenReturn(List.of());
        when(competitionRepository.findAllById(List.of(7L))).thenReturn(List.of(
                valid
        ));
        when(competitionRepository.findAllById(List.of(8L))).thenReturn(List.of(
                mismatched
        ));

        FeaturedResponse response = homeService.getFeatured();

        assertEquals("FAILED", response.global().status());
        assertEquals("FAILED", response.domestic().status());
        assertEquals("SUCCESS", response.domestic().byCountryCode().get("GOOD_CODE").status());
        assertEquals("FAILED", response.domestic().byCountryCode().get("BAD_CODE").status());
        assertEquals(1, response.domestic().byCountryCode().get("GOOD_CODE").items().size());
        assertTrue(response.domestic().byCountryCode().get("BAD_CODE").items().isEmpty());
    }

    @Test
    void getFeatured_shouldIsolateDomesticCatalogFailuresAndRejectMissingName() {
        Map<String, List<Long>> domestic = new LinkedHashMap<>();
        domestic.put("VALID_CODE", List.of(5L));
        domestic.put("ERROR_CODE", List.of(6L));
        when(homeProperties.getGlobalCompetitionIds()).thenReturn(List.of(4L));
        when(homeProperties.getDomestic()).thenReturn(domestic);
        Competition blankName = competition(4L, " ");
        Competition valid = domesticCompetition(5L, "Valid Domestic", "VALID_CODE");
        when(competitionRepository.findAllById(List.of(4L))).thenReturn(List.of(
                blankName
        ));
        when(competitionRepository.findAllById(List.of(5L))).thenReturn(List.of(
                valid
        ));
        when(competitionRepository.findAllById(List.of(6L)))
                .thenThrow(new DataAccessResourceFailureException("test failure"));

        FeaturedResponse response = homeService.getFeatured();

        assertEquals("FAILED", response.global().status());
        assertEquals("FAILED", response.domestic().status());
        assertEquals("SUCCESS", response.domestic().byCountryCode().get("VALID_CODE").status());
        assertEquals("FAILED", response.domestic().byCountryCode().get("ERROR_CODE").status());
        assertEquals(1, response.domestic().byCountryCode().get("VALID_CODE").items().size());
    }

    private static Competition competition(Long id, String name) {
        Competition competition = mock(Competition.class);
        when(competition.getId()).thenReturn(id);
        when(competition.getName()).thenReturn(name);
        return competition;
    }

    private static Competition domesticCompetition(Long id, String name, String countryCode) {
        Competition competition = competition(id, name);
        when(competition.getCountryCode()).thenReturn(countryCode);
        return competition;
    }
}
