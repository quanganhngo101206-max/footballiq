package com.footballiq.match.controller;

import com.footballiq.home.dto.HomeResponse;
import com.footballiq.home.dto.HomeSectionResponse;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchGrouping;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchListTemplateTest {

    @Test
    void homeAndMatchPagesRenderGroupedMatchRows() {
        TemplateEngine engine = templateEngine();
        MatchListResponse match = new MatchListResponse(
                1L,
                "Home FC",
                "Away FC",
                OffsetDateTime.parse("2026-11-25T18:00:00+07:00"),
                true,
                "NOT_STARTED",
                null,
                null,
                "FRESH",
                null,
                "Premier League",
                "2026/2027"
        );
        List<MatchListResponse> matches = List.of(match);
        LocalDate date = LocalDate.of(2026, 11, 25);
        var days = MatchGrouping.groupByDayAndCompetition(matches);

        String home = engine.process("home", webContext(Map.of(
                "home", new HomeResponse(new HomeSectionResponse<>("SUCCESS", matches)),
                "matchDays", days,
                "competitionOptions", Map.of(),
                "competitionSeasons", List.of(),
                "selectedDate", date,
                "today", date,
                "loggedIn", false,
                "isAdmin", false
        )));
        String matchList = engine.process("matches/list", webContext(Map.of(
                "matches", matches,
                "matchDays", days,
                "competitionOptions", Map.of(),
                "competitionSeasons", List.of(),
                "today", date,
                "loggedIn", false,
                "isAdmin", false
        )));

        assertTrue(home.contains("Home FC"));
        assertTrue(home.contains("Premier League"));
        assertTrue(matchList.contains("Away FC"));
        assertTrue(matchList.contains("18:00"));
    }

    private static TemplateEngine templateEngine() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(false);

        TemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
        return engine;
    }

    private static WebContext webContext(Map<String, Object> variables) {
        var application = JakartaServletWebApplication.buildApplication(new MockServletContext());
        var exchange = application.buildExchange(
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        );
        return new WebContext(exchange, Locale.forLanguageTag("vi"), variables);
    }
}
