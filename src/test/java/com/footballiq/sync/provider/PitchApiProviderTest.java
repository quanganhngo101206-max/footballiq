package com.footballiq.sync.provider;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class PitchApiProviderTest {

    private MockRestServiceServer server;
    private PitchApiProvider provider;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://pitchapi.test");
        server = MockRestServiceServer.bindTo(builder).build();
        provider = new PitchApiProvider(builder.build());
    }

    private void respondWith(String json) {
        server.expect(anything()).andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    void validResponse_isMapped() {
        respondWith("""
                {"data":{"matches":[{"id":"m1","time_utc":"2026-08-15T14:00:00Z","status":"finished",
                "home_team":{"id":"A","name":"Team A"},"away_team":{"id":"B","name":"Team B"},
                "score_home":1,"score_away":0}]}}""");

        FootballApiProvider.FetchResult result = provider.fetchMatches("l_1", "2026/2027");

        assertEquals(1, result.matches().size());
        assertEquals(0, result.invalidCount());
    }

    @Test
    void wellFormedEmptyList_isNotAnError() {
        respondWith("{\"data\":{\"matches\":[]}}");

        FootballApiProvider.FetchResult result = provider.fetchMatches("l_1", "2026/2027");

        assertEquals(0, result.matches().size());
        assertEquals(0, result.invalidCount());
    }

    @Test
    void catalogResponse_mapsProviderLeagueAndSeasonFields() {
        respondWith("""
                {"data":{"leagues":[
                  {"id":"l_1","name":"Premier League","country_code":"ENG",
                   "image_url":"https://example.test/league.webp",
                   "seasons":["2025/2026","2026/2027"],"is_free":true}
                ]}}
                """);

        var catalog = provider.fetchCatalog();

        assertEquals(1, catalog.size());
        assertEquals("l_1", catalog.get(0).externalId());
        assertEquals("ENG", catalog.get(0).countryCode());
        assertEquals(true, catalog.get(0).freeTierAvailable());
        assertEquals(List.of("2025/2026", "2026/2027"), catalog.get(0).seasons());
    }

    @Test
    void catalogResponse_allowsUnknownFreeTierAvailability() {
        respondWith("""
                {"data":{"leagues":[
                  {"id":"l_1","name":"Premier League","country_code":"ENG",
                   "seasons":["2026/2027"]}
                ]}}
                """);

        var catalog = provider.fetchCatalog();

        assertEquals(1, catalog.size());
        assertNull(catalog.get(0).freeTierAvailable());
    }

    @Test
    void catalogResponse_ignoresLongCountryCodeWithoutDroppingLeague() {
        respondWith("""
                {"data":{"leagues":[
                  {"id":"l_1","name":"League One","country_code":"England",
                   "is_free":true,"seasons":["2026/2027"]},
                  {"id":"l_2","name":"League Two","country_code":"ESP",
                   "is_free":false,"seasons":["2026/2027"]}
                ]}}
                """);

        var catalog = provider.fetchCatalog();

        assertEquals(2, catalog.size());
        assertNull(catalog.get(0).countryCode());
        assertEquals("ESP", catalog.get(1).countryCode());
    }

    @Test
    void malformedCatalogResponse_isProviderFailure() {
        respondWith("{\"data\":{\"leagues\":[{\"id\":\"l_1\",\"name\":\"League\"}]}}");

        assertThrows(FootballApiException.class, () -> provider.fetchCatalog());
    }

    @Test
    void missingDataWrapper_isMalformed() {
        respondWith("{}");

        assertThrows(FootballApiException.class, () -> provider.fetchMatches("l_1", "2026/2027"));
    }

    @Test
    void missingMatchesField_isMalformed() {
        respondWith("{\"data\":{}}");

        assertThrows(FootballApiException.class, () -> provider.fetchMatches("l_1", "2026/2027"));
    }

    @Test
    void eventsResponse_isMappedAndDistinguishesAvailableEmptyList() {
        respondWith("""
                {"data":{"match_id":"m1","events":[
                  {"event_type":"Goal","minute":34,"minute_added":2,"team_id":"A",
                   "player":{"name":"Player A"},"score_home":1,"score_away":0},
                  {"event_type":"Substitution","minute":62,"minute_added":0,"team_id":"B",
                   "player":{"name":"Player B"},"sub_in_player":{"name":"Player C"}}
                ]}}
                """);

        FootballApiProvider.EventFetchResult result = provider.fetchEvents("m1");

        assertEquals(true, result.available());
        assertEquals(2, result.events().size());
        assertEquals("Goal", result.events().get(0).type());
        assertEquals("Player A", result.events().get(0).playerName());
        assertEquals("Player C", result.events().get(1).substituteName());
    }

    @Test
    void eventsEndpointWithEmptyList_isAvailableButContainsNoEvents() {
        respondWith("{\"data\":{\"match_id\":\"m1\",\"events\":[]}}");

        FootballApiProvider.EventFetchResult result = provider.fetchEvents("m1");

        assertEquals(true, result.available());
        assertEquals(0, result.events().size());
    }

    @Test
    void malformedEventsResponse_isProviderFailure() {
        respondWith("{\"data\":{}}");

        assertThrows(FootballApiException.class, () -> provider.fetchEvents("m1"));
    }

    @Test
    void lineupsResponse_mapsStartersSubsAndTrustedPlayerImages() {
        respondWith("""
                {"data":{
                  "home":{"formation":"4-3-3","confirmed":true,"coach":{"name":"Coach A"},
                    "starters":[{"player_id":"p1","name":"Player One","shirt_number":"9",
                      "position_id":4,"is_captain":true,"pitch_x":0.5,"pitch_y":0.89}],
                    "subs":[{"player_id":"p2","name":"Player Two","shirt_number":"12",
                      "position_id":2,"is_captain":false,"pitch_x":0,"pitch_y":0}]},
                  "away":{"formation":"4-4-2","confirmed":false,"starters":[],"subs":[]}
                }}
                """);
        respondWith("""
                {"data":[
                  {"player":{"id":"p1","image_url":"https://cdn.pitchapi.dev/images/players/1.webp"}},
                  {"player":{"id":"p2","image_url":"https://cdn.pitchapi.dev/players/2.webp"}}
                ]}
                """);

        var result = provider.fetchLineups("m1");

        assertEquals(true, result.available());
        assertEquals("4-3-3", result.home().formation());
        assertEquals("Coach A", result.home().coach());
        assertEquals(true, result.home().confirmed());
        assertEquals("p1", result.home().starters().get(0).externalId());
        assertEquals(true, result.home().starters().get(0).captain());
        assertEquals("https://cdn.pitchapi.dev/images/players/1.webp",
                result.home().starters().get(0).imageUrl());
        assertEquals("https://cdn.pitchapi.dev/players/2.webp",
                result.home().substitutes().get(0).imageUrl());
        assertEquals(false, result.away().confirmed());
        server.verify();
    }

    @Test
    void lineupsResponse_ignoresImagesFromUntrustedHosts() {
        respondWith("""
                {"data":{"home":{"starters":[{"player_id":"p1","name":"Player One"}],"subs":[]},
                         "away":{"starters":[],"subs":[]}}}
                """);
        respondWith("""
                {"data":[{"player":{"id":"p1","image_url":"https://images.example.test/player.webp"}}]}
                """);

        var result = provider.fetchLineups("m1");

        assertNull(result.home().starters().get(0).imageUrl());
    }

    @Test
    void lineupsEndpointNotFound_isReportedAsUnavailable() {
        server.expect(anything()).andRespond(withStatus(HttpStatus.NOT_FOUND));

        var result = provider.fetchLineups("m1");

        assertEquals(false, result.available());
        assertNull(result.home());
        server.verify();
    }

    @Test
    void httpError_isProviderFailure() {
        server.expect(anything()).andRespond(withServerError());

        assertThrows(FootballApiException.class, () -> provider.fetchMatches("l_1", "2026/2027"));
    }
}