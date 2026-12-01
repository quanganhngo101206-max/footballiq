package com.footballiq.home.service;

import com.footballiq.home.dto.HomeResponse;
import com.footballiq.home.dto.HomeSectionResponse;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class HomeService {

    private static final Logger log = LoggerFactory.getLogger(HomeService.class);
    private static final ZoneId GUEST_TIMEZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private static final Duration UPCOMING_WINDOW = Duration.ofHours(24);
    private static final Duration RECENTLY_FINISHED_WINDOW = Duration.ofHours(48);

    private final MatchService matchService;
    private final Clock clock;

    public HomeService(MatchService matchService, Clock clock) {
        this.matchService = matchService;
        this.clock = clock;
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