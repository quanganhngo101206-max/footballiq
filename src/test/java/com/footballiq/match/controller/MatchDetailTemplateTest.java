package com.footballiq.match.controller;

import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchLineupService;
import com.footballiq.sync.model.MatchLineupData;
import org.junit.jupiter.api.Test;
import org.thymeleaf.TemplateEngine;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockServletContext;
import org.thymeleaf.context.WebContext;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.web.servlet.JakartaServletWebApplication;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchDetailTemplateTest {

    @Test
    void detailPageRendersLineupsBenchAndPlayerPhotoUrls() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        resolver.setCacheable(false);

        TemplateEngine engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        MatchLineupData.Player starter = new MatchLineupData.Player(
                "p1", "Player One", "9", 4, true, 0.5, 0.8,
                "https://cdn.pitchapi.dev/players/1.webp", null
        );
        MatchLineupData.Player substitute = new MatchLineupData.Player(
                "p2", "Player Two", "12", 2, false, 0.0, 0.0, null, null
        );
        MatchLineupData.TeamLineup home = new MatchLineupData.TeamLineup(
                "4-3-3", true, null, "Coach A", List.of(starter), List.of(substitute)
        );
        MatchLineupData.TeamLineup away = new MatchLineupData.TeamLineup(
                "4-4-2", true, null, null, List.of(), List.of()
        );
        MatchListResponse match = new MatchListResponse(
                1L, "Home", "Away", OffsetDateTime.parse("2026-11-25T18:00:00+07:00"),
                true, "FINISHED", 2, 1, "FRESH",
                OffsetDateTime.parse("2026-11-25T17:00:00+07:00"), "League", "2026/2027"
        );

        var application = JakartaServletWebApplication.buildApplication(new MockServletContext());
        var exchange = application.buildExchange(
                new MockHttpServletRequest(),
                new MockHttpServletResponse()
        );
        WebContext context = new WebContext(exchange, Locale.forLanguageTag("vi"), Map.of(
                "match", match,
                "lineupView", new MatchLineupService.LineupView(
                        new MatchLineupData(true, home, away),
                        false,
                        null
                ),
                "loggedIn", false,
                "isAdmin", false
        ));

        String html = engine.process("matches/detail", context);

        assertTrue(html.contains("Đội hình ra sân"));
        assertTrue(html.contains("Player One"));
        assertTrue(html.contains("Player Two"));
        assertTrue(html.contains("https://cdn.pitchapi.dev/players/1.webp"));
        assertTrue(html.contains("Dự bị"));
    }
}
