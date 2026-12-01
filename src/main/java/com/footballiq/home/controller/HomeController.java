package com.footballiq.home.controller;

import com.footballiq.common.response.ApiResponse;
import com.footballiq.common.time.UserTimezoneResolver;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.home.dto.HomeApiResponse;
import com.footballiq.home.dto.HomeResponse;
import com.footballiq.home.service.HomeService;
import com.footballiq.match.service.MatchGrouping;
import com.footballiq.sync.config.SyncProperties;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;

@Controller
public class HomeController {
    private final HomeService homeService;
    private final CompetitionSeasonService competitionSeasonService;
    private final SyncProperties syncProperties;
    private final Clock clock;
    private final UserTimezoneResolver userTimezoneResolver;

    public HomeController(
            HomeService homeService,
            CompetitionSeasonService competitionSeasonService,
            SyncProperties syncProperties,
            Clock clock,
            UserTimezoneResolver userTimezoneResolver
    ) {
        this.homeService = homeService;
        this.competitionSeasonService = competitionSeasonService;
        this.syncProperties = syncProperties;
        this.clock = clock;
        this.userTimezoneResolver = userTimezoneResolver;
    }

    @GetMapping("/api/v1/home")
    @ResponseBody
    public ApiResponse<HomeApiResponse> getHome(
            @RequestParam(required = false) Long competitionSeasonId,
            @RequestParam(required = false) Long competitionId,
            Authentication authentication
    ) {
        ZoneId timezone = userTimezoneResolver.resolve(authentication);
        String authenticatedEmail = authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)
                ? authentication.getName()
                : null;
        return ApiResponse.success(
                "Lấy dữ liệu trang chủ",
                homeService.getHomeApi(
                        competitionSeasonId,
                        competitionId,
                        timezone,
                        authenticatedEmail
                )
        );
    }

    @GetMapping({"/", "/home"})
    public String home(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long competitionSeasonId,
            @RequestParam(required = false) Long competitionId,
            Authentication authentication,
            Model model
    ) {
        ZoneId timezone = userTimezoneResolver.resolve(authentication);
        LocalDate selectedDate = date == null
                ? LocalDate.now(clock.withZone(timezone))
                : date;
        HomeResponse home = homeService.getHomeForDate(
                selectedDate,
                competitionSeasonId,
                competitionId,
                timezone
        );
        model.addAttribute("home", home);
        model.addAttribute("matchDays", MatchGrouping.groupByDayAndCompetition(home.fixtures().items()));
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
        model.addAttribute("selectedCompetitionSeasonId", competitionSeasonId);
        model.addAttribute("selectedCompetitionId", competitionId);
        model.addAttribute("selectedDate", selectedDate);
        model.addAttribute("today", LocalDate.now(clock.withZone(timezone)));
        return "home";
    }
}
