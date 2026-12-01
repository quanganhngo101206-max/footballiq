package com.footballiq.match.controller;

import com.footballiq.common.time.UserTimezoneResolver;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.sync.config.SyncProperties;
import com.footballiq.match.service.MatchService;
import com.footballiq.match.service.MatchLineupService;
import com.footballiq.match.service.MatchGrouping;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.Clock;
import java.time.ZoneId;
import java.util.LinkedHashMap;

@Controller
public class MatchPageController {
    private final MatchService matchService;
    private final MatchLineupService matchLineupService;
    private final CompetitionSeasonService competitionSeasonService;
    private final SyncProperties syncProperties;
    private final Clock clock;
    private final UserTimezoneResolver userTimezoneResolver;

    public MatchPageController(
            MatchService matchService,
            MatchLineupService matchLineupService,
            CompetitionSeasonService competitionSeasonService,
            SyncProperties syncProperties,
            Clock clock,
            UserTimezoneResolver userTimezoneResolver
    ) {
        this.matchService = matchService;
        this.matchLineupService = matchLineupService;
        this.competitionSeasonService = competitionSeasonService;
        this.syncProperties = syncProperties;
        this.clock = clock;
        this.userTimezoneResolver = userTimezoneResolver;
    }

    @GetMapping("/matches")
    public String listMatches(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long competitionSeasonId,
            @RequestParam(required = false) Long competitionId,
            Authentication authentication,
            Model model
    ) {
        ZoneId timezone = userTimezoneResolver.resolve(authentication);
        var matches = matchService.getMatches(date, competitionSeasonId, competitionId, timezone);
        model.addAttribute("matches", matches);
        model.addAttribute("matchDays", MatchGrouping.groupByDayAndCompetition(matches));
        var catalog = competitionSeasonService.listSyncEnabledCatalog(syncProperties.getSourceName());
        model.addAttribute("competitionSeasons", catalog);
        model.addAttribute(
                "competitionOptions",
                catalog.stream()
                        .collect(LinkedHashMap::new,
                                (map, season) -> map.putIfAbsent(
                                        season.competitionId(),
                                        season.competitionName()
                                ),
                                LinkedHashMap::putAll)
        );
        model.addAttribute("selectedDate", date);
        model.addAttribute("today", LocalDate.now(clock.withZone(timezone)));
        model.addAttribute("selectedCompetitionSeasonId", competitionSeasonId);
        model.addAttribute("selectedCompetitionId", competitionId);
        return "matches/list";
    }

    @GetMapping("/matches/{matchId}")
    public String matchDetail(@PathVariable Long matchId, Authentication authentication, Model model) {
        model.addAttribute(
                "match",
                matchService.getMatchDetail(matchId, userTimezoneResolver.resolve(authentication))
        );
        model.addAttribute("lineupView", matchLineupService.getLineups(matchId));
        return "matches/detail";
    }
}