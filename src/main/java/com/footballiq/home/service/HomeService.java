package com.footballiq.home.service;

import com.footballiq.competition.entity.Competition;
import com.footballiq.competition.repository.CompetitionRepository;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.follow.dto.FollowedCompetitionResponse;
import com.footballiq.follow.dto.FollowedTeamResponse;
import com.footballiq.follow.service.FollowService;
import com.footballiq.home.config.HomeProperties;
import com.footballiq.home.dto.DomesticFeaturedResponse;
import com.footballiq.home.dto.FeaturedCompetitionResponse;
import com.footballiq.home.dto.FeaturedResponse;
import com.footballiq.home.dto.FollowingSectionResponse;
import com.footballiq.home.dto.HomeApiResponse;
import com.footballiq.home.dto.HomeResponse;
import com.footballiq.home.dto.HomeSectionResponse;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

@Service
public class HomeService {

    private static final Logger log = LoggerFactory.getLogger(HomeService.class);
    private static final ZoneId GUEST_TIMEZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final Duration UPCOMING_WINDOW = Duration.ofHours(24);
    private static final Duration RECENTLY_FINISHED_WINDOW = Duration.ofHours(48);
    private static final Duration RECENT_RESULTS_WINDOW = Duration.ofHours(48);
    private static final int UPCOMING_DAYS = 7;

    private final MatchService matchService;
    private final CompetitionRepository competitionRepository;
    private final HomeProperties homeProperties;
    private final FollowService followService;
    private final Clock clock;

    public HomeService(
            MatchService matchService,
            CompetitionRepository competitionRepository,
            HomeProperties homeProperties,
            FollowService followService,
            Clock clock
    ) {
        this.matchService = matchService;
        this.competitionRepository = competitionRepository;
        this.homeProperties = homeProperties;
        this.followService = followService;
        this.clock = clock;
    }

    public HomeApiResponse getHomeApi(
            Long competitionSeasonId,
            Long competitionId,
            ZoneId timezone,
            String authenticatedEmail
    ) {
        Objects.requireNonNull(timezone, "timezone is required");

        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, timezone);
        HomeSectionResponse<MatchListResponse> fixtures;
        HomeSectionResponse<MatchListResponse> live;
        HomeSectionResponse<MatchListResponse> todaySection;
        HomeSectionResponse<MatchListResponse> upcoming;
        HomeSectionResponse<MatchListResponse> recentResults;

        MatchService.HomeMatchLists homeMatches = null;
        try {
            homeMatches = matchService.getHomeMatches(
                    competitionSeasonId,
                    competitionId,
                    timezone
            );
        } catch (DataAccessException exception) {
            log.error("Failed to load Home match data", exception);
        }

        live = new HomeSectionResponse<>("UNAVAILABLE", List.of());
        if (homeMatches == null) {
            todaySection = failedMatchSection();
            upcoming = failedMatchSection();
            recentResults = failedMatchSection();
        } else {
            List<MatchListResponse> matches = homeMatches.sectionMatches();
            todaySection = section(filterToday(matches, today, timezone));
            upcoming = section(filterUpcoming(matches, today, now, timezone));
            recentResults = section(filterRecentResults(matches, now));
        }

        fixtures = homeMatches == null
                ? failedMatchSection()
                : legacyFixtures(homeMatches.legacyMatches(), now);

        return new HomeApiResponse(
                fixtures,
                live,
                todaySection,
                getFeatured(),
                upcoming,
                recentResults,
                getFollowing(authenticatedEmail)
        );
    }

    private HomeSectionResponse<MatchListResponse> legacyFixtures(
            List<MatchListResponse> matches,
            Instant now
    ) {
        List<MatchListResponse> fixtureMatches = new ArrayList<>(matches);
        sortHomeMatches(fixtureMatches, now);
        return section(fixtureMatches);
    }

    private static HomeSectionResponse<MatchListResponse> section(
            List<MatchListResponse> matches
    ) {
        return new HomeSectionResponse<>(
                matches.isEmpty() ? "EMPTY" : "SUCCESS",
                matches
        );
    }

    private static HomeSectionResponse<MatchListResponse> failedMatchSection() {
        return new HomeSectionResponse<>("FAILED", List.of());
    }

    private static List<MatchListResponse> filterToday(
            List<MatchListResponse> matches,
            LocalDate today,
            ZoneId timezone
    ) {
        Instant start = today.atStartOfDay(timezone).toInstant();
        Instant end = today.plusDays(1).atStartOfDay(timezone).toInstant();
        return matches.stream()
                .filter(match -> {
                    Instant matchTime = match.matchTime().toInstant();
                    return !matchTime.isBefore(start) && matchTime.isBefore(end);
                })
                .toList();
    }

    private static List<MatchListResponse> filterUpcoming(
            List<MatchListResponse> matches,
            LocalDate today,
            Instant now,
            ZoneId timezone
    ) {
        Instant end = today.plusDays(UPCOMING_DAYS).atStartOfDay(timezone).toInstant();
        return matches.stream()
                .filter(match -> "NOT_STARTED".equals(normalizeStatus(match.status())))
                .filter(match -> {
                    Instant matchTime = match.matchTime().toInstant();
                    if (!match.matchTimeKnown()) {
                        LocalDate matchDate = match.matchTime().toLocalDate();
                        return !matchDate.isBefore(today)
                                && matchDate.isBefore(today.plusDays(UPCOMING_DAYS));
                    }
                    return !matchTime.isBefore(now) && matchTime.isBefore(end);
                })
                .toList();
    }

    private static List<MatchListResponse> filterRecentResults(
            List<MatchListResponse> matches,
            Instant now
    ) {
        Instant start = now.minus(RECENT_RESULTS_WINDOW);
        return matches.stream()
                .filter(match -> "FINISHED".equals(normalizeStatus(match.status())))
                .filter(match -> {
                    Instant matchTime = match.matchTime().toInstant();
                    return matchTime.isAfter(start) && !matchTime.isAfter(now);
                })
                .toList();
    }

    private static String normalizeStatus(String status) {
        return status == null ? "" : status.toUpperCase(Locale.ROOT);
    }

    private FollowingSectionResponse getFollowing(String authenticatedEmail) {
        if (authenticatedEmail == null || authenticatedEmail.isBlank()) {
            return new FollowingSectionResponse("UNAVAILABLE", List.of(), List.of());
        }

        List<FollowedTeamResponse> teams = null;
        List<FollowedCompetitionResponse> competitions = null;
        boolean failed = false;

        try {
            teams = followService.getFollowedTeams(authenticatedEmail);
        } catch (DataAccessException | BusinessException exception) {
            failed = true;
            log.error("Failed to load Home Following teams", exception);
        }

        try {
            competitions = followService.getFollowedCompetitions(authenticatedEmail);
        } catch (DataAccessException | BusinessException exception) {
            failed = true;
            log.error("Failed to load Home Following competitions", exception);
        }

        if (failed) {
            return new FollowingSectionResponse("FAILED", teams, competitions);
        }

        boolean hasFollows = !teams.isEmpty() || !competitions.isEmpty();
        return new FollowingSectionResponse(
                hasFollows ? "SUCCESS" : "EMPTY",
                teams,
                competitions
        );
    }

    public FeaturedResponse getFeatured() {
        HomeSectionResponse<FeaturedCompetitionResponse> global =
                loadFeaturedGroup("global", homeProperties.getGlobalCompetitionIds(), null);

        Map<String, HomeSectionResponse<FeaturedCompetitionResponse>> domesticGroups =
                new LinkedHashMap<>();
        Map<String, List<Long>> configuredGroups = homeProperties.getDomestic();
        if (configuredGroups != null) {
            configuredGroups.forEach((countryCode, competitionIds) ->
                    domesticGroups.put(
                            countryCode,
                            loadFeaturedGroup(
                                    "domestic",
                                    competitionIds,
                                    countryCode
                            )
                    )
            );
        }

        String domesticStatus = getDomesticStatus(domesticGroups);
        return new FeaturedResponse(
                global,
                new DomesticFeaturedResponse(domesticStatus, domesticGroups)
        );
    }

    private HomeSectionResponse<FeaturedCompetitionResponse> loadFeaturedGroup(
            String groupName,
            List<Long> configuredIds,
            String requiredCountryCode
    ) {
        if (configuredIds == null || configuredIds.isEmpty()) {
            return new HomeSectionResponse<>("EMPTY", List.of());
        }

        if (configuredIds.stream().anyMatch(id -> id == null)) {
            log.error("Invalid Home Featured configuration group={} contains a null competition ID",
                    groupName);
            return new HomeSectionResponse<>("FAILED", List.of());
        }

        List<Competition> competitions;
        try {
            competitions = competitionRepository.findAllById(configuredIds);
        } catch (DataAccessException exception) {
            log.error("Failed to load Home Featured catalog group={} countryCode={}",
                    groupName, requiredCountryCode, exception);
            return new HomeSectionResponse<>("FAILED", List.of());
        }

        Map<Long, Competition> competitionsById = new LinkedHashMap<>();
        for (Competition competition : competitions) {
            if (competition.getId() != null) {
                competitionsById.putIfAbsent(competition.getId(), competition);
            }
        }

        List<FeaturedCompetitionResponse> items = new ArrayList<>();
        for (Long configuredId : configuredIds) {
            Competition competition = competitionsById.get(configuredId);
            if (competition == null
                    || competition.getName() == null
                    || competition.getName().isBlank()
                    || (requiredCountryCode != null
                    && !requiredCountryCode.equals(competition.getCountryCode()))) {
                log.error(
                        "Invalid Home Featured competition group={} countryCode={} competitionId={}",
                        groupName,
                        requiredCountryCode,
                        configuredId
                );
                return new HomeSectionResponse<>("FAILED", List.of());
            }
            items.add(new FeaturedCompetitionResponse(
                    competition.getId(),
                    competition.getName(),
                    competition.getCountryCode()
            ));
        }

        return new HomeSectionResponse<>("SUCCESS", items);
    }

    private static String getDomesticStatus(
            Map<String, HomeSectionResponse<FeaturedCompetitionResponse>> groups
    ) {
        if (groups.isEmpty() || groups.values().stream()
                .allMatch(group -> "EMPTY".equals(group.status()))) {
            return "EMPTY";
        }
        if (groups.values().stream().anyMatch(group -> "FAILED".equals(group.status()))) {
            return "FAILED";
        }
        return "SUCCESS";
    }

    public HomeResponse getHome() {
        return getHome(null);
    }

    public HomeResponse getHome(Long competitionSeasonId) {
        return getHome(competitionSeasonId, null);
    }

    public HomeResponse getHome(Long competitionSeasonId, Long competitionId) {
        return getHome(competitionSeasonId, competitionId, GUEST_TIMEZONE);
    }

    public HomeResponse getHome(Long competitionSeasonId, Long competitionId, ZoneId timezone) {
        HomeSectionResponse<MatchListResponse> fixtures =
                loadFixtures(null, competitionSeasonId, competitionId, timezone);

        return new HomeResponse(fixtures);
    }

    public HomeResponse getHomeForDate(
            LocalDate date,
            Long competitionSeasonId,
            Long competitionId
    ) {
        return getHomeForDate(date, competitionSeasonId, competitionId, GUEST_TIMEZONE);
    }

    public HomeResponse getHomeForDate(
            LocalDate date,
            Long competitionSeasonId,
            Long competitionId,
            ZoneId timezone
    ) {
        HomeSectionResponse<MatchListResponse> fixtures =
                loadFixtures(date, competitionSeasonId, competitionId, timezone);
        return new HomeResponse(fixtures);
    }

    private HomeSectionResponse<MatchListResponse> loadFixtures(
            LocalDate date,
            Long competitionSeasonId,
            Long competitionId,
            ZoneId timezone
    ) {
        try {
            Instant now = clock.instant();

            List<MatchListResponse> matches = new ArrayList<>(
                    matchService.getMatches(date, competitionSeasonId, competitionId, timezone)
            );

            sortHomeMatches(matches, now);

            return new HomeSectionResponse<>(matches.isEmpty() ? "EMPTY" : "SUCCESS", matches);

        } catch (RuntimeException e) {
            log.error("Failed to load home fixtures", e);

            return new HomeSectionResponse<>("FAILED", List.of());
        }
    }

    private void sortHomeMatches(List<MatchListResponse> matches, Instant now) {
        matches.sort((first, second) -> {
            int firstPriority = getPriority(first, now);
            int secondPriority = getPriority(second, now);

            if (firstPriority != secondPriority) {
                return Integer.compare(firstPriority, secondPriority);
            }

            Instant firstTime = first.matchTime().toInstant();
            Instant secondTime = second.matchTime().toInstant();

            return switch (firstPriority) {
                case 1 -> firstTime.compareTo(secondTime);
                case 2, 3 -> secondTime.compareTo(firstTime);
                default -> 0;
            };
        });
    }

    private int getPriority(MatchListResponse match, Instant now) {
        String status = match.status() == null ? "" : match.status().toUpperCase(Locale.ROOT);

        Instant matchTime = match.matchTime().toInstant();

        // Priority 0: Live matches
        if ("LIVE".equals(status)) {
            return 0;
        }

        // Priority 1: Upcoming matches within 24 hours
        if ("NOT_STARTED".equals(status) && matchTime.isAfter(now) && !matchTime.isAfter(now.plus(UPCOMING_WINDOW))) {
            return 1;
        }

        // Priority 2: Finished matches within the past 48 hours
        if ("FINISHED".equals(status) && !matchTime.isAfter(now) && matchTime.isAfter(now.minus(RECENTLY_FINISHED_WINDOW))) {
            return 2;
        }

        // Priority 3: Remaining matches
        return 3;
    }
}